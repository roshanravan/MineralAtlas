from contextlib import closing
import json
from pathlib import Path
import sqlite3
import tempfile
import unittest

from PIL import Image
from pipeline import formula_display, run


class MigrationTest(unittest.TestCase):
    def setUp(self):
        workspace = tempfile.TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.root = Path(workspace.name)
        self.source = self.root / "source.sqlite"
        self.dest = self.root / "science.sqlite"
        self.photos = self.root / "photos"
        self.photos.mkdir()
        connection = sqlite3.connect(self.source)
        self.addCleanup(connection.close)
        connection.executescript("""
            CREATE TABLE dbo_Strunz(StrunzID TEXT, Description TEXT);
            CREATE TABLE dbo_CrystalClasses(CrystalClassID INTEGER, UnitCellType TEXT, CrystalClass TEXT, SpaceGroup TEXT);
            CREATE TABLE dbo_Elements(ElementID INTEGER, Name TEXT, Symbol TEXT);
            CREATE TABLE dbo_Lusters(Lusterid INTEGER, Describe TEXT);
            CREATE TABLE dbo_Varieties(VarietyID INTEGER, MineralID INTEGER, VarietyName TEXT, OfficialName TEXT);
            CREATE TABLE dbo_Minerals(
                MineralID INTEGER, MineralName TEXT, Formula TEXT, MineralGroup TEXT, TypeLocal TEXT,
                TitleImageID TEXT, StrunzID TEXT, CrystalClassID INTEGER, CommentI TEXT, CommentII TEXT,
                NameOrigin TEXT, HardnessMin REAL, HardnessMax REAL, DensityMin REAL, DensityMax REAL,
                Luster TEXT, Cleavage TEXT, Tenacity TEXT, Streak TEXT, Color TEXT, Opacity TEXT,
                OpticalType TEXT, Sign TEXT, RIa REAL, RIa2 REAL, RIb REAL, RIb2 REAL, RIc REAL, RIc2 REAL,
                Habit TEXT, Twinning TEXT, SpaceGroup TEXT, ALength REAL, BLength REAL, CLength REAL);
            INSERT INTO dbo_Minerals
                (MineralID,MineralName,Formula,TitleImageID,HardnessMin,HardnessMax,DensityMin,DensityMax,CrystalClassID)
                VALUES (3,'  Fixture   Alpha  ','X2Y3','m1',0,5,5,4,99), (4,'Fixture Beta',NULL,'m3',4,5,2,3,NULL);
            INSERT INTO dbo_Varieties VALUES (1,3,'Fixture Alias','Fixture Alpha');
            INSERT INTO dbo_Varieties VALUES (2,99,'Unlinked Alias',NULL);
        """)
        with Image.new("RGB", (8, 8)) as image:
            image.save(self.photos / "m1.jpg", "JPEG")
        (self.photos / "m2.jpg").write_bytes((self.photos / "m1.jpg").read_bytes())
        (self.photos / "bad.jpg").write_bytes(b"invalid")

    def test_preserves_raw_values_and_validates_relationships(self):
        original = self.source.read_bytes()
        report = run(self.source, self.photos, output=self.dest)
        self.assertEqual(self.source.read_bytes(), original)
        self.assertTrue(report["validation"]["valid"])
        self.assertEqual(report["photos"]["missing"], ["m3"])
        self.assertEqual(report["photos"]["orphaned"], ["bad", "m2"])
        self.assertEqual(report["photos"]["unreadable"], ["bad"])
        self.assertEqual(list(report["photos"]["exact_duplicate_groups"].values()), [["m1.jpg", "m2.jpg"]])
        self.assertEqual(report["review"]["crystal"], [{"id": 3, "value": 99}])
        self.assertEqual(report["review"]["variety_mineral"], [{"id": 2, "value": 99}])
        with closing(sqlite3.connect(self.dest)) as db:
            self.assertEqual(db.execute("SELECT hardness_min,hardness_max,density_min,density_max FROM physical WHERE mineral_id=3").fetchone(),
                             (None, 5, None, None))
            self.assertEqual(db.execute("SELECT name,formula_display,crystal_class_id FROM mineral WHERE id=3").fetchone(),
                             ("Fixture Alpha", "X₂Y₃", None))
            self.assertEqual(db.execute("SELECT mineral_id,photo_id FROM mineral_photo").fetchall(), [(3, "m1")])
            self.assertEqual(db.execute("SELECT docid FROM mineral_search WHERE mineral_search MATCH ?", ('"Ali*"',)).fetchall(), [(3,)])
            raw = db.execute("SELECT payload FROM raw_record WHERE source_table='dbo_Minerals' ORDER BY source_row").fetchone()
            self.assertEqual(json.loads(raw[0])["HardnessMin"], 0)
            self.assertEqual(json.loads(raw[0])["MineralName"], "  Fixture   Alpha  ")

    def test_duplicate_keys_block_migration(self):
        with closing(sqlite3.connect(self.source)) as db, db:
            db.execute("INSERT INTO dbo_Minerals SELECT * FROM dbo_Minerals WHERE MineralID=3")
        report = run(self.source, output=self.dest)
        self.assertFalse(report["source_valid_for_migration"])
        self.assertEqual(report["tables"]["dbo_Minerals"]["duplicate_keys"], {3: 2})
        self.assertFalse(self.dest.exists())

    def test_identical_inputs_produce_identical_output(self):
        run(self.source, self.photos, output=self.dest)
        first = self.dest.read_bytes()
        run(self.source, self.photos, output=self.dest)
        self.assertEqual(self.dest.read_bytes(), first)

    def test_formula_display_preserves_uncertain_syntax(self):
        self.assertEqual(formula_display(" CuSO4  ·  5H2O "), "CuSO₄ · 5H₂O")
        self.assertEqual(formula_display("Mg0.5Fe0.5"), "Mg0.5Fe0.5")
        self.assertEqual(formula_display("X2 � H2O"), "X2 � H2O")
        self.assertIsNone(formula_display(" "))
