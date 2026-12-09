# Dataset examples

Typical good and bad rows of the dataset for the rules of SPEC.md section 2. Rows are copied from `data/*.csv`;
`...` — the rest of the row is cut.

## Parsing

- `"039482492X";"C is for Clown: A Circus of \"C\" Words, (Bright &amp; early books for beginning beginners)";"Stan Berenstain";"1972";...`
  → 8 columns; title `C is for Clown: A Circus of "C" Words, (Bright & early books for beginning beginners)`.
  The `;` inside `&amp;` is not a separator, `\"` → `"`.
- bad: a row with 4 columns instead of 8 → `ERROR` `malformed row`.
- `users.csv` has a value with a line break inside quotes — one record on two lines:
  ```
  "275081";"cernusco s
  , milan, italy";NULL
  ```

## Encoding

- `books.csv`: `Der KÃ?Â¶nig in Gelb.` → `Der König in Gelb.`; `Suhrkamp TaschenbÃ?Â¼cher` → `Suhrkamp Taschenbücher`.
- `users.csv` (ISO-8859-1): `buitenpost, fryslân, netherlands`, `itaí, são paulo, brazil`.

## Books

**ISBN**

- good: `"096788330x";"Duncan Delaney and the Cadillac of Doom";...` → `096788330X`
- good: `"0486404242<TAB>";"War in Kind: And Other Poems";...` → `0486404242`
- good: `"B00009ANY9";"Cane River";...` → ASIN, valid
- bad: `"3518365479<90";"Suhrkamp TaschenbÃ?Â¼cher, Nr.47, Frost";...` → `ERROR` `invalid isbn`
- duplicate: `"042511774X";"Breathing Lessons";...` and later `"042511774x";"Breathing Lessons";...` → the first
  row stays, the other row is rejected: `ERROR` `duplicate isbn`

**Book-Title**

- `Low-Carb Dieting For Dummies` + U+00A0 at the end → `Low-Carb Dieting For Dummies`
- `\"O\" Is for Outlaw` → `"O" Is for Outlaw`, case does not change
- `OUT OF THE SILENT PLANET` → unchanged

**Book-Author**

- `Mary-Kate &amp; Ashley Olsen` → `Mary-Kate & Ashley Olsen`
- `Warren  Bennis` (two spaces) → `Warren Bennis`
- `C S Lewis`, `C.S. Lewis` → one author `C. S. Lewis`
- `John Grisham` (first in the file), `JOHN GRISHAM` → one author `John Grisham`
- `SUZANNE FISHER STAPLES` (only in capitals) → `Suzanne Fisher Staples`
- `Not Applicable (Na )` → a normal author name, the book is imported

**Year-Of-Publication**

- good: `1972`, `2005`
- `0`, `2030` → `NULL`, `INFO`; the book is imported

**Publisher**

- `Little Brown &amp; Co` → `Little Brown & Co`
- `Scholastic` (first in the file), `SCHOLASTIC` → one publisher `Scholastic`
- `Not Applicable` → a normal publisher name

**Image-URL**

- good: `http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg`
- bad: a URL without `http://` / `https://` → `ERROR` `invalid url`
- bad: an empty column → `ERROR` `empty column`

## Readers

**User-ID**

- bad: `abc`, `-5` → `ERROR` `invalid user id`
- duplicate (the same `User-ID` again) → the first row stays, the other row is rejected: `ERROR` `duplicate user id`

**Age**

- good: `"3145";"austin, texas, usa";"34"`
- `NULL` → `NULL`, no message
- `"0"`, `"244"` → `NULL`, `INFO`; the reader is imported

**Location**

| `Location` | Tags |
|---|---|
| `austin, texas, usa` | `austin`, `texas`, `usa` |
| `barcelona, barcelona, spain` | `barcelona`, `spain` |
| `ferrol / spain, alabama, spain` | `ferrol`, `spain`, `alabama` |
| `toronto/scarborough, ontario, canada` | `toronto`, `scarborough`, `ontario`, `canada` |
| `&#321;ód&#378;, lodzkie, poland` | `łódź`, `lodzkie`, `poland` |
| `weston, ,` | `weston`, `INFO` |
| `berlin, n/a, germany` | `berlin`, `germany`, `INFO` |
| `seville, n, spain` | `seville`, `spain`, `INFO` |
| `n/a, n/a, n/a` | `ERROR` `no tags` |
| `, ,` | `ERROR` `no tags` |

## Ratings

**ISBN**

- `076791404x` → `076791404X`
- `01402.5448X` → `014025448X`
- `014=0270590` → `0140270590`
- `#069580216X` → `069580216X`
- `\"0094749809` → `0094749809`
- bad: `LÜBBE01720/2` → `LBBE017202` → `ERROR` `invalid isbn`
- the book is not in `books.csv` (`0099106507`) → `ERROR` `unknown isbn`

**User-ID**

- the reader is rejected (`n/a, n/a, n/a`) or not in `users.csv` → `ERROR` `unknown user`

**Book-Rating**

- good: `1`–`10`; `0` → saved, but not counted in search
- bad: `11` → `ERROR` `invalid rating`

**Duplicates**

- `"26055";"014=0270590";"8"` and `"26055";"0140270590";"0"` → `8` stays, `ERROR` `duplicate rating`
- `"84784";"01401.77396";"8"` and `"84784";"0140177396";"8"` → the first stays, `ERROR` `duplicate rating`
