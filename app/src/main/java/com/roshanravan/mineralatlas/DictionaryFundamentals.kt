package com.roshanravan.mineralatlas

internal fun readDictionaryFundamentals(lines: Sequence<String>): Sequence<DictionaryEntry> =
    lines.filter(String::isNotBlank).map { line ->
        val columns = line.split('|')
        require(columns.size == 6 && columns.take(3).all(String::isNotBlank))
        val category = DictionaryCategory.valueOf(columns[1])
        val source = when (category) {
            DictionaryCategory.Treatment -> "https://www.gia.edu/gem-treatment"
            DictionaryCategory.Mineralogy -> "https://cnmnc.units.it/index.php"
            DictionaryCategory.Crystallography, DictionaryCategory.Physical -> null
            else -> "https://www.gia.edu/gem-encyclopedia"
        }
        DictionaryEntry(columns[0], columns[2], category,
            aliases = columns[4].split('~').filter(String::isNotBlank),
            profiles = listOfNotNull(columns[3].takeIf(String::isNotBlank)),
            source = source, additionalCategories = DictionaryCategory.entries
                .filter { it.label == columns[5] }.toSet())
    }
