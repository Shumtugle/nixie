# Talking to a translator

Nixie does not translate. It hands lines of text to an application that
does, and puts the answers back into the page. This is the whole of what
passes between them; anything else — engines, models, downloads, language
detection — belongs to the translator.

The browser shows a translate entry in the page menu only when such an
application is installed. Nothing points at a shop, and nothing is bundled.

## Who answers

- Package: `io.github.shumtugle.tolk`
- Service action: `io.github.shumtugle.tolk.TRANSLATE`
- Permission the service should demand: `io.github.shumtugle.tolk.SPEAK`,
  `protectionLevel="signature"` — only applications signed with the same key
  are answered.

The browser declares `<uses-permission>` for that permission and lists the
package in `<queries>`; without the second, Android would not let it see the
service at all.

## What passes

A bound service with a `Messenger`. No AIDL, no library, no generated code
on either side.

**The browser sends** `Message.what = 1`, `replyTo` set to its own
messenger, with a `Bundle`:

| Key | Type | Meaning |
|---|---|---|
| `from` | String | the language of the page, or `""` for "work it out" |
| `into` | String | the language wanted, as the reader's language module names itself |
| `marks` | int[] | the number of each line, as the browser counts them |
| `lines` | String[] | the lines themselves, in the same order as `marks` |

**The translator answers** `Message.what = 2` with a `Bundle`:

| Key | Type | Meaning |
|---|---|---|
| `marks` | int[] | the numbers it is answering for |
| `lines` | String[] | the translated lines, in the same order |
| `trouble` | String | present only when nothing can be done; the browser stops |

The browser sends the next armful when an answer arrives, so a translator
that answers in order never has more than one armful in hand. An armful is
about 48 KB of text: a binder transaction is roughly a megabyte, and the
armful stays well inside it.

Lines the translator does not answer for are put back untranslated. A
conversation with no answer for thirty seconds is abandoned and the reader
is told, once.

## What the browser does not send

The address of the page, its title, the tab it came from, cookies, or
anything about the reader. The translator sees lines of text and two
language names.

## What the browser does with the answers

Only text nodes are taken from the page, so the markup, the links and the
buttons are untouched and a longer or shorter translation cannot break the
layout. Scripts, styles, fields the reader types into, code blocks and
anything marked `translate="no"` are left alone, and so is text that holds
no letters. The originals stay in the tab: the same menu entry puts the
page back in its own words.

## Proving it without a translator

The bench has a proving switch. With it on, every line comes back marked
rather than translated, so the taking apart and putting back of live pages
can be tried while the translator is still being written.
