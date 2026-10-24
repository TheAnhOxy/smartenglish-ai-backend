-- V24: Clean URL-encoded (%2C, %2c, %28, %29) and HTML entities from vocabulary & content tables

UPDATE content.word_meanings
SET meaning_vi = REPLACE(
    REPLACE(
        REPLACE(
            REPLACE(
                REPLACE(
                    REPLACE(
                        REPLACE(meaning_vi, '%2C', ','),
                        '%2c', ','
                    ),
                    '%28', '('
                ),
                '%29', ')'
            ),
            '&quot;', '"'
        ),
        '&#39;', ''''
    ),
    '&amp;', '&'
)
WHERE meaning_vi LIKE '%%2%' OR meaning_vi LIKE '%&quot;%' OR meaning_vi LIKE '%&#39;%' OR meaning_vi LIKE '%&amp;%';

UPDATE content.word_meanings
SET meaning_en = REPLACE(
    REPLACE(
        REPLACE(
            REPLACE(
                REPLACE(
                    REPLACE(
                        REPLACE(meaning_en, '%2C', ','),
                        '%2c', ','
                    ),
                    '%28', '('
                ),
                '%29', ')'
            ),
            '&quot;', '"'
        ),
        '&#39;', ''''
    ),
    '&amp;', '&'
)
WHERE meaning_en LIKE '%%2%' OR meaning_en LIKE '%&quot;%' OR meaning_en LIKE '%&#39;%' OR meaning_en LIKE '%&amp;%';

UPDATE content.word_meanings
SET example_vi = REPLACE(
    REPLACE(
        REPLACE(
            REPLACE(example_vi, '%2C', ','),
            '%2c', ','
        ),
        '%28', '('
    ),
    '%29', ')'
)
WHERE example_vi LIKE '%%2%';

UPDATE content.word_examples
SET sentence_vi = REPLACE(
    REPLACE(
        REPLACE(
            REPLACE(sentence_vi, '%2C', ','),
            '%2c', ','
        ),
        '%28', '('
    ),
    '%29', ')'
)
WHERE sentence_vi LIKE '%%2%';
