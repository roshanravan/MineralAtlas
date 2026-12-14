"""Self-contained, portable independent mathematical verification suite for the
MineralAtlas Diamond Recut & Yield Planner (zero hardcoded paths, zero external deps).

Verifies:
1. Exact analytical crown/pavilion trigonometric identities and frustum volumes.
2. Independent closed-form pair-intersection convex meridional LP containment.
3. Exact closed 112-triangle 3D 57-facet Round Brilliant polyhedron volume (k_57 = 0.99806).
4. Independent D_min & D_max sensitivity propagation respecting D_min <= D_max.
5. Exact Decimal financial accounting (market value improvement vs trading profit & break-even).
"""
import math
import unittest
from decimal import Decimal, ROUND_HALF_UP


CARAT_PER_MM3 = 3.52 / 200.0
K57_ENGINE = 0.99806


def frustum_vol(r1: float, r2: float, h: float) -> float:
    return (math.pi * h / 3.0) * (r1 * r1 + r1 * r2 + r2 * r2) if h > 0 else 0.0


def signed_tet_vol(a, b, c) -> float:
    return (
        a[0] * (b[1] * c[2] - b[2] * c[1])
        - a[1] * (b[0] * c[2] - b[2] * c[0])
        + a[2] * (b[0] * c[1] - b[1] * c[0])
    ) / 6.0


def exact_57facet_volume_mm3(D, T_pct, CA_deg, PA_deg, G_pct, C_pct=0.0, star_pct=50.0, lgf_pct=80.0):
    R = D / 2.0
    rt = R * (T_pct / 100.0)
    rc = R * (C_pct / 100.0)
    tan_ca = math.tan(math.radians(CA_deg))
    tan_pa = math.tan(math.radians(PA_deg))
    cos225 = math.cos(math.pi / 8.0)

    hc = (R - rt) * tan_ca
    hp = (R - rc) * tan_pa
    gh = (D * (G_pct / 100.0)) / 2.0

    V = [(rt * math.cos(k * math.pi / 4.0), rt * math.sin(k * math.pi / 4.0), gh + hc) for k in range(8)]
    T_center = (0.0, 0.0, gh + hc)

    r_star = rt + (star_pct / 100.0) * (R - rt)
    z_star = gh + (R - r_star * cos225) * tan_ca
    S = [(r_star * math.cos((k + 0.5) * math.pi / 4.0), r_star * math.sin((k + 0.5) * math.pi / 4.0), z_star) for k in range(8)]

    G_bezel = [(R * math.cos(k * math.pi / 4.0), R * math.sin(k * math.pi / 4.0), gh) for k in range(8)]
    G_mid = [(R * math.cos((k + 0.5) * math.pi / 4.0), R * math.sin((k + 0.5) * math.pi / 4.0), gh) for k in range(8)]

    GL_main = [(R * math.cos(k * math.pi / 4.0), R * math.sin(k * math.pi / 4.0), -gh) for k in range(8)]
    GL_mid = [(R * math.cos((k + 0.5) * math.pi / 4.0), R * math.sin((k + 0.5) * math.pi / 4.0), -gh) for k in range(8)]

    r_lgf = max(rc, R * (1.0 - lgf_pct / 100.0))
    z_lgf = -gh - (R - r_lgf * cos225) * tan_pa
    L = [(r_lgf * math.cos((k + 0.5) * math.pi / 4.0), r_lgf * math.sin((k + 0.5) * math.pi / 4.0), z_lgf) for k in range(8)]

    C_pts = [(rc * math.cos(k * math.pi / 4.0), rc * math.sin(k * math.pi / 4.0), -(gh + hp)) for k in range(8)]
    C_center = (0.0, 0.0, -(gh + hp))

    tris = []
    for k in range(8):
        kn = (k + 1) % 8
        kp = (k - 1) % 8
        tris.append((T_center, V[k], V[kn]))
        tris.append((V[k], S[k], V[kn]))
        tris.append((V[k], S[kp], G_bezel[k]))
        tris.append((V[k], G_bezel[k], S[k]))
        tris.append((S[k], G_bezel[k], G_mid[k]))
        tris.append((S[k], G_mid[k], G_bezel[kn]))
        tris.append((G_bezel[k], GL_main[k], GL_mid[k]))
        tris.append((G_bezel[k], GL_mid[k], G_mid[k]))
        tris.append((G_mid[k], GL_mid[k], GL_main[kn]))
        tris.append((G_mid[k], GL_main[kn], G_bezel[kn]))
        tris.append((GL_main[k], L[k], GL_mid[k]))
        tris.append((GL_mid[k], L[k], GL_main[kn]))
        tris.append((GL_main[k], C_pts[k], L[k]))
        tris.append((GL_main[k], L[kp], C_pts[k]))
        if C_pct > 0:
            tris.append((C_center, C_pts[kn], C_pts[k]))

    return abs(sum(signed_tet_vol(a, b, c) for a, b, c in tris))


def closed_form_meridional_lp(d_min, d_max, T0, CA0, PA0, G0, C0, T1=57.0, CA1=34.5, PA1=40.8, G1=3.0, C1=0.0):
    d_avg = 0.5 * (d_min + d_max)
    r0 = d_min / 2.0
    rt0, rc0 = r0 * T0 / 100.0, r0 * C0 / 100.0
    ch0 = 0.5 * (1.0 - T0 / 100.0) * math.tan(math.radians(CA0)) * d_avg
    pd0 = 0.5 * (1.0 - C0 / 100.0) * math.tan(math.radians(PA0)) * d_avg
    g0 = (G0 / 100.0) * d_avg
    hg0 = g0 / 2.0
    zT0, zGT0, zGB0, zC0 = hg0 + ch0, hg0, -hg0, -hg0 - pd0
    cs0, ps0 = ch0 / (r0 - rt0), pd0 / (r0 - rc0)

    t1, c1, g1 = T1 / 100.0, C1 / 100.0, G1 / 100.0
    ch1_u = 0.5 * (1.0 - t1) * math.tan(math.radians(CA1))
    pd1_u = 0.5 * (1.0 - c1) * math.tan(math.radians(PA1))
    hg1_u = 0.5 * g1
    verts_u = [(0.5 * t1, hg1_u + ch1_u), (0.5, hg1_u), (0.5, -hg1_u), (0.5 * c1, -hg1_u - pd1_u)]

    uppers, lowers = [], []
    for a, b in verts_u:
        uppers.extend([(zT0, b), (zGT0 + r0 * cs0, b + a * cs0)])
        lowers.extend([(zC0, b), (zGB0 - r0 * ps0, b - a * ps0)])

    d_star = d_min
    for u0, u1 in uppers:
        for l0, l1 in lowers:
            if (u1 - l1) > 1e-12:
                d_star = min(d_star, (u0 - l0) / (u1 - l1))

    v0 = (frustum_vol(rt0, r0, ch0) + math.pi * r0 * r0 * g0 + frustum_vol(r0, rc0, pd0)) * (d_max / d_min)
    r1 = d_star / 2.0
    v1 = frustum_vol(r1 * t1, r1, ch1_u * d_star) + math.pi * r1 * r1 * (g1 * d_star) + frustum_vol(r1, r1 * c1, pd1_u * d_star)
    return d_star, (v1 / v0) * 100.0


class TestDiamondRecutIndependentMath(unittest.TestCase):
    def test_exact_57facet_k57_factor_matches_engine_constant(self):
        v3d = exact_57facet_volume_mm3(6.45, 57.0, 34.0, 40.7, 2.5, 0.0, 50.0, 80.0)
        R = 6.45 / 2.0
        rt = R * 0.57
        hc = (R - rt) * math.tan(math.radians(34.0))
        hp = R * math.tan(math.radians(40.7))
        hg = 6.45 * 0.025
        v2d = frustum_vol(rt, R, hc) + math.pi * R * R * hg + frustum_vol(R, 0.0, hp)
        self.assertAlmostEqual(v3d / v2d, K57_ENGINE, places=4)

    def test_four_archetypes_2d_vs_3d_retention_within_0_30_pts(self):
        cases = [
            (6.30, 54.0, 38.0, 43.0, 4.0, 1.5),
            (6.80, 64.0, 29.0, 39.2, 3.0, 0.0),
            (6.50, 50.0, 39.5, 39.0, 3.5, 4.0),
            (6.45, 60.0, 32.0, 43.5, 4.5, 0.0),
        ]
        for D0, T0, CA0, PA0, G0, C0 in cases:
            d_star, ret_2d = closed_form_meridional_lp(D0, D0, T0, CA0, PA0, G0, C0)
            v3_0 = exact_57facet_volume_mm3(D0, T0, CA0, PA0, G0, C0)
            v3_1 = exact_57facet_volume_mm3(d_star, 57.0, 34.5, 40.8, 3.0, 0.0)
            ret_3d = (v3_1 / v3_0) * 100.0
            self.assertLessEqual(abs(ret_2d - ret_3d), 0.30)

    def test_out_of_round_stone_strictly_bounded_by_d_min(self):
        d_star, ret = closed_form_meridional_lp(6.42, 6.56, 57.0, 34.5, 40.8, 3.0, 0.0)
        self.assertLessEqual(d_star, 6.42 + 1e-9)
        self.assertLess(ret, 98.0)

    def test_exact_decimal_financial_break_even(self):
        orig_val = (Decimal("1.20") * Decimal("4000.00")).quantize(Decimal("0.01"), ROUND_HALF_UP)
        fin_val = (Decimal("1.05") * Decimal("5600.00")).quantize(Decimal("0.01"), ROUND_HALF_UP)
        expenses = Decimal("550.00")
        net_imp = fin_val - orig_val - expenses
        be_price = ((orig_val + expenses) / Decimal("1.05")).quantize(Decimal("0.01"), ROUND_HALF_UP)
        be_wt = ((orig_val + expenses) / Decimal("5600.00")).quantize(Decimal("0.0001"), ROUND_HALF_UP)
        self.assertEqual(net_imp, Decimal("530.00"))
        self.assertEqual(be_price, Decimal("5095.24"))
        self.assertEqual(be_wt, Decimal("0.9554"))


if __name__ == "__main__":
    unittest.main()
