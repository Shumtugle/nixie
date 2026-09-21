# Language modules

The browser speaks English. Every other language is a module: one plain
text file that gives each word of the interface in that language. The
browser carries no translations of its own.

A module is taken in one of three ways:

- open the module file from any page — the browser recognises it by its
  first line and offers to take it, naming the site it came from;
- Settings → Language → Import, with the file on the phone;
- or fill the words in by hand on that same page.

A word left empty stays English, so a half-finished module is still usable.

## The files here

- `template.txt` — every key with its English source and an empty value.
  This is the form to fill.
- `ru.txt` — a complete module, as an example of tone and length.

## Rules for a module

**Encoding and lines.** UTF-8, lines ending in LF. One value per line. No
tabs inside a value. No markup, no quotation marks around values.

**The first line stays exactly as it is:**

```
# a language for this browser
```

The browser recognises a module by this line. Do not translate it.

**The module line** names the language in the language itself:

```
module Suomi
```

**Each entry** is a comment with the English source, then the key, a tab,
and the value:

```
# open in a new tab
open_new_tab	Avaa uudessa välilehdessä
```

- Never change or translate a key.
- Keep every key, in the order of the template.
- Keep the comment lines as they are; they are the source, not decoration.
- A value may be left empty; the browser shows the English then.

**Capitals.** The English source is written in lower case. Write each value
the way the language writes a word on a phone button or menu: in most
languages with a capital first letter.

**Length.** Most values sit on capsules and in menus: keep them as short as
the language allows. The keys starting with `help_` are paragraphs of the
help page and the ones ending in `_what` are one-line explanations; those
are full sentences and should read naturally.

**Dates.** The weekday and month keys are the words as they appear inside a
date. In languages that change the month's form in a date (Polish
"września", not "wrzesień"), give that form. `date_form` is the pattern
of a full date, with three tokens that must stay as they are:

```
{w}  the weekday
{d}  the day of the month, in figures
{m}  the month
```

English and Russian use `{w}, {d} {m}`; Finnish might use
`{w} {d}. {m}`.

**Units and short forms.** `min`, `kb`, `mb` are the language's usual
abbreviations for minutes, kilobytes and megabytes.

**Questions.** Values whose source ends in a question mark are questions put
to the reader; keep the question.

**Right-to-left languages** need nothing special: plain text, no direction
marks.

**Numbers in text.** Where the source has none, add none. Figures are always
drawn by the browser itself.

## File names

`<code>.txt`, where the code is the language's short tag: `fi.txt`,
`sv.txt`, `uk.txt`, `de.txt`, `fr.txt`, `es.txt`, `ar.txt`, `he.txt`,
`kk.txt`, `ky.txt`, `ur.txt`, `zh.txt`.

## Publishing

Put the files where a page can link to them, served as plain text in
UTF-8. A page with a link per language is all that is needed: the reader
taps a link, the browser opens the file, recognises it and asks.

## Checking a module

Before publishing, check that:

- the first line is unchanged;
- the number of key lines equals the template's;
- every key matches the template, in the same order;
- `date_form` still holds `{w}`, `{d}` and `{m}`;
- no value contains a tab.

In the browser, Settings → Language shows how many words are filled.
