package io.github.shumtugle.nixie;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Text documents, turned into a page the browser can lay out.
 *
 * Markdown is not stripped but drawn: the browser has a typesetter, so the
 * hashes become headings and the asterisks emphasis. Plain text keeps its
 * lines. Word processor files are zips with one document of XML inside,
 * read here by hand; what they say about fonts is left behind, what they
 * say about structure — headings, lists, bold, tables — is kept.
 *
 * Everything that comes out is escaped first and marked up after, so no
 * markup in a file ever reaches the page as markup. Links go only to the
 * web or to mail; pictures are shown as their names, since a file on the
 * phone has no business fetching things from the network when it is read.
 */
final class Scroll {

    static final String MARKDOWN = "md";
    static final String PLAIN = "plain";
    static final String CODE = "code";
    static final String WORD = "docx";
    static final String OPEN = "odt";

    /** Larger than this is not laid out as a page. */
    static final int MOST = 8 * 1024 * 1024;

    private Scroll() {
    }

    /** What reader a file wants, or null when there is none here. */
    static String kind(String type, String name) {
        String t = type == null ? "" : type.split(";")[0].trim().toLowerCase(Locale.ROOT);
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (ends(n, ".md", ".markdown", ".mdown") || t.equals("text/markdown")
                || t.equals("text/x-markdown")) {
            return MARKDOWN;
        }
        if (ends(n, ".docx") || t.equals(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) {
            return WORD;
        }
        if (ends(n, ".odt") || t.equals("application/vnd.oasis.opendocument.text")) {
            return OPEN;
        }
        if (ends(n, ".json", ".csv", ".tsv", ".log", ".ini", ".cfg", ".conf", ".yaml",
                ".yml", ".toml", ".xml", ".properties", ".srt", ".vtt", ".tex")) {
            return CODE;
        }
        if (ends(n, ".txt", ".text", ".nfo") || t.equals("text/plain")) {
            return PLAIN;
        }
        return null;
    }

    private static boolean ends(String name, String... tails) {
        for (int i = 0; i < tails.length; i++) {
            if (name.endsWith(tails[i])) {
                return true;
            }
        }
        return false;
    }

    /** The page body for a file's bytes, or null when they cannot be read. */
    static String body(String kind, byte[] bytes) {
        try {
            if (WORD.equals(kind)) {
                return word(bytes);
            }
            if (OPEN.equals(kind)) {
                return open(bytes);
            }
            String text = decoded(bytes);
            if (MARKDOWN.equals(kind)) {
                return markdown(text);
            }
            return plain(text, CODE.equals(kind));
        } catch (Exception broken) {
            Trace.note("text unreadable " + broken.getClass().getSimpleName());
            return null;
        }
    }

    // ------------------------------------------------------------ encodings

    /**
     * The text in the bytes. A mark at the start settles it; otherwise the
     * bytes are tried as UTF-8 and, if that fails, read as the older
     * Cyrillic encodings, whichever of the two gives more ordinary letters.
     */
    static String decoded(byte[] b) throws CharacterCodingException {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xEF && (b[1] & 0xFF) == 0xBB
                && (b[2] & 0xFF) == 0xBF) {
            return new String(b, 3, b.length - 3, Charset.forName("UTF-8"));
        }
        if (b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xFE) {
            return new String(b, 2, b.length - 2, Charset.forName("UTF-16LE"));
        }
        if (b.length >= 2 && (b[0] & 0xFF) == 0xFE && (b[1] & 0xFF) == 0xFF) {
            return new String(b, 2, b.length - 2, Charset.forName("UTF-16BE"));
        }
        try {
            return Charset.forName("UTF-8").newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(b)).toString();
        } catch (CharacterCodingException notUtf) {
            String windows = new String(b, Charset.forName("windows-1251"));
            String koi = new String(b, Charset.forName("KOI8-R"));
            return usual(koi) > usual(windows) ? koi : windows;
        }
    }

    /** How much of a text is the commonest lower-case Cyrillic letters. */
    private static int usual(String text) {
        int count = 0;
        String common = "\u043e\u0435\u0430\u0438\u043d\u0442\u0441\u0440\u0432";
        int limit = Math.min(text.length(), 20000);
        for (int i = 0; i < limit; i++) {
            if (common.indexOf(text.charAt(i)) >= 0) {
                count++;
            }
        }
        return count;
    }

    static String escaped(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    out.append("&amp;");
                    break;
                case '<':
                    out.append("&lt;");
                    break;
                case '>':
                    out.append("&gt;");
                    break;
                case '"':
                    out.append("&quot;");
                    break;
                case '\'':
                    out.append("&#39;");
                    break;
                default:
                    out.append(c);
            }
        }
        return out.toString();
    }

    // --------------------------------------------------------------- plain

    /** Lines kept as they are; code-like files in a fixed-width face. */
    static String plain(String text, boolean code) {
        return "<pre class='" + (code ? "code" : "prose") + "'>"
            + escaped(text.replace("\r\n", "\n").replace('\r', '\n')) + "</pre>";
    }

    // ------------------------------------------------------------ markdown

    private static final Pattern HEADING = Pattern.compile("^ {0,3}(#{1,6})\\s+(.*?)\\s*#*\\s*$");
    private static final Pattern RULE = Pattern.compile("^ {0,3}([-*_])( *\\1){2,} *$");
    private static final Pattern BULLET = Pattern.compile("^( *)([-*+])\\s+(.*)$");
    private static final Pattern NUMBER = Pattern.compile("^( *)(\\d{1,9})[.)]\\s+(.*)$");
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})\\s*([^`\\s]*).*$");
    private static final Pattern QUOTE = Pattern.compile("^ {0,3}> ?(.*)$");
    private static final Pattern TABLE_LINE = Pattern.compile(
        "^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*$");

    /** Markdown into markup, block by block. */
    static String markdown(String source) {
        String[] lines = source.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder out = new StringBuilder();
        ArrayList<String> para = new ArrayList<String>();
        int i = 0;
        while (i < lines.length) {
            String line = lines[i];
            Matcher m;

            if ((m = FENCE.matcher(line)).matches()) {
                flush(out, para);
                String fence = m.group(1);
                StringBuilder code = new StringBuilder();
                i++;
                while (i < lines.length && !lines[i].trim().startsWith(fence)) {
                    code.append(lines[i]).append('\n');
                    i++;
                }
                i++;
                out.append("<pre class=code>").append(escaped(code.toString())).append("</pre>");
                continue;
            }
            if (line.trim().length() == 0) {
                flush(out, para);
                i++;
                continue;
            }
            if (para.isEmpty() && line.startsWith("    ")) {
                StringBuilder code = new StringBuilder();
                while (i < lines.length && (lines[i].startsWith("    ")
                        || lines[i].trim().length() == 0)) {
                    code.append(lines[i].length() >= 4 ? lines[i].substring(4) : "").append('\n');
                    i++;
                }
                out.append("<pre class=code>").append(escaped(code.toString().replaceAll("\\n+$",
                    "\n"))).append("</pre>");
                continue;
            }
            if ((m = HEADING.matcher(line)).matches()) {
                flush(out, para);
                int level = m.group(1).length();
                out.append("<h").append(level + 1 > 6 ? 6 : level + 1).append(" class=hd>")
                    .append(inline(m.group(2))).append("</h").append(level + 1 > 6 ? 6 : level + 1)
                    .append('>');
                i++;
                continue;
            }
            if (!para.isEmpty() && line.matches("^ {0,3}=+\\s*$")) {
                String title = joined(para);
                para.clear();
                out.append("<h2 class=hd>").append(inline(title)).append("</h2>");
                i++;
                continue;
            }
            if (!para.isEmpty() && line.matches("^ {0,3}-+\\s*$")) {
                String title = joined(para);
                para.clear();
                out.append("<h3 class=hd>").append(inline(title)).append("</h3>");
                i++;
                continue;
            }
            if (RULE.matcher(line).matches()) {
                flush(out, para);
                out.append("<hr>");
                i++;
                continue;
            }
            if (QUOTE.matcher(line).matches()) {
                flush(out, para);
                StringBuilder inner = new StringBuilder();
                while (i < lines.length && (m = QUOTE.matcher(lines[i])).matches()) {
                    inner.append(m.group(1)).append('\n');
                    i++;
                }
                out.append("<blockquote>").append(markdown(inner.toString()))
                    .append("</blockquote>");
                continue;
            }
            if (line.contains("|") && i + 1 < lines.length
                    && TABLE_LINE.matcher(lines[i + 1]).matches()) {
                flush(out, para);
                i = table(lines, i, out);
                continue;
            }
            if (BULLET.matcher(line).matches() || NUMBER.matcher(line).matches()) {
                flush(out, para);
                i = list(lines, i, out);
                continue;
            }
            para.add(line);
            i++;
        }
        flush(out, para);
        return out.toString();
    }

    private static String joined(ArrayList<String> para) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < para.size(); i++) {
            String l = para.get(i);
            boolean hard = l.endsWith("  ") || l.endsWith("\\");
            String bare = l.endsWith("\\") ? l.substring(0, l.length() - 1) : l.trim();
            text.append(bare.trim());
            if (i < para.size() - 1) {
                text.append(hard ? "\u0000" : " ");
            }
        }
        return text.toString();
    }

    private static void flush(StringBuilder out, ArrayList<String> para) {
        if (para.isEmpty()) {
            return;
        }
        out.append("<p>").append(inline(joined(para)).replace("\u0000", "<br>")).append("</p>");
        para.clear();
    }

    /** A list and the lists inside it, told apart by how far they are indented. */
    private static int list(String[] lines, int start, StringBuilder out) {
        Matcher first = BULLET.matcher(lines[start]);
        boolean ordered = !first.matches();
        if (ordered) {
            first = NUMBER.matcher(lines[start]);
            first.matches();
        }
        int indent = first.group(1).length();
        out.append(ordered ? "<ol>" : "<ul>");
        int i = start;
        while (i < lines.length) {
            Matcher m = BULLET.matcher(lines[i]);
            boolean isItem = m.matches();
            if (!isItem) {
                m = NUMBER.matcher(lines[i]);
                isItem = m.matches();
            }
            if (!isItem) {
                if (lines[i].trim().length() == 0) {
                    boolean goesOn = i + 1 < lines.length
                        && (BULLET.matcher(lines[i + 1]).matches()
                        || NUMBER.matcher(lines[i + 1]).matches());
                    if (!goesOn) {
                        break;
                    }
                    i++;
                    continue;
                }
                if (lines[i].startsWith(" ") && lines[i].trim().length() > 0) {
                    out.append(' ').append(inline(lines[i].trim()));
                    i++;
                    continue;
                }
                break;
            }
            int depth = m.group(1).length();
            if (depth > indent + 1) {
                i = list(lines, i, out);
                continue;
            }
            if (depth < indent) {
                break;
            }
            /* A numbered list right after a bulleted one is a list of its own. */
            boolean numbered = !BULLET.matcher(lines[i]).matches();
            if (numbered != ordered) {
                break;
            }
            String text = m.group(3);
            String box = "";
            if (text.startsWith("[ ] ")) {
                box = "<span class=box>\u2610</span> ";
                text = text.substring(4);
            } else if (text.startsWith("[x] ") || text.startsWith("[X] ")) {
                box = "<span class=box>\u2611</span> ";
                text = text.substring(4);
            }
            if (i > start) {
                out.append("</li>");
            }
            out.append("<li>").append(box).append(inline(text));
            i++;
        }
        out.append("</li>").append(ordered ? "</ol>" : "</ul>");
        return i;
    }

    private static int table(String[] lines, int start, StringBuilder out) {
        out.append("<div class=wide><table><thead><tr>");
        String[] head = cells(lines[start]);
        for (int c = 0; c < head.length; c++) {
            out.append("<th>").append(inline(head[c])).append("</th>");
        }
        out.append("</tr></thead><tbody>");
        int i = start + 2;
        while (i < lines.length && lines[i].contains("|") && lines[i].trim().length() > 0) {
            String[] row = cells(lines[i]);
            out.append("<tr>");
            for (int c = 0; c < row.length; c++) {
                out.append("<td>").append(inline(row[c])).append("</td>");
            }
            out.append("</tr>");
            i++;
        }
        out.append("</tbody></table></div>");
        return i;
    }

    private static String[] cells(String line) {
        String t = line.trim();
        if (t.startsWith("|")) {
            t = t.substring(1);
        }
        if (t.endsWith("|")) {
            t = t.substring(0, t.length() - 1);
        }
        String[] parts = t.split("(?<!\\\\)\\|", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim().replace("\\|", "|");
        }
        return parts;
    }

    private static final Pattern CODE_SPAN = Pattern.compile("`([^`]+)`");
    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)\\]\\(([^)\\s]+)[^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\(([^)\\s]+)[^)]*\\)");
    private static final Pattern AUTO = Pattern.compile("&lt;((?:https?://|mailto:)[^&\\s]+)&gt;");
    private static final Pattern BARE = Pattern.compile(
        "(?<![\"'=\\w/])(https?://[^\\s<]+[^\\s<.,;:!?)\\]'\"])");

    /**
     * Emphasis, code, links. Code spans are set aside first so nothing
     * inside them is touched; everything is escaped before any tag is made.
     */
    static String inline(String raw) {
        ArrayList<String> kept = new ArrayList<String>();
        Matcher m = CODE_SPAN.matcher(raw);
        StringBuffer spare = new StringBuffer();
        while (m.find()) {
            kept.add("<code>" + escaped(m.group(1)) + "</code>");
            m.appendReplacement(spare, Matcher.quoteReplacement("\u0001" + (kept.size() - 1)
                + "\u0002"));
        }
        m.appendTail(spare);
        String t = escaped(spare.toString());

        m = IMAGE.matcher(t);
        spare = new StringBuffer();
        while (m.find()) {
            String alt = m.group(1).length() > 0 ? m.group(1) : m.group(2);
            m.appendReplacement(spare, Matcher.quoteReplacement("<span class=pic>" + alt
                + "</span>"));
        }
        m.appendTail(spare);
        t = spare.toString();

        m = LINK.matcher(t);
        spare = new StringBuffer();
        while (m.find()) {
            String target = m.group(2);
            String made = safeTarget(target)
                ? "<a href=\"" + target + "\">" + m.group(1) + "</a>"
                : m.group(1);
            kept.add(made);
            m.appendReplacement(spare, Matcher.quoteReplacement("\u0001" + (kept.size() - 1)
                + "\u0002"));
        }
        m.appendTail(spare);
        t = spare.toString();

        m = AUTO.matcher(t);
        spare = new StringBuffer();
        while (m.find()) {
            kept.add("<a href=\"" + m.group(1) + "\">" + m.group(1) + "</a>");
            m.appendReplacement(spare, Matcher.quoteReplacement("\u0001" + (kept.size() - 1)
                + "\u0002"));
        }
        m.appendTail(spare);
        t = spare.toString();

        m = BARE.matcher(t);
        spare = new StringBuffer();
        while (m.find()) {
            kept.add("<a href=\"" + m.group(1) + "\">" + m.group(1) + "</a>");
            m.appendReplacement(spare, Matcher.quoteReplacement("\u0001" + (kept.size() - 1)
                + "\u0002"));
        }
        m.appendTail(spare);
        t = spare.toString();

        t = t.replaceAll("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*", "<strong>$1</strong>");
        t = t.replaceAll("(?<![\\w])__(?=\\S)(.+?)(?<=\\S)__(?![\\w])", "<strong>$1</strong>");
        t = t.replaceAll("(?<![*\\w])\\*(?=\\S)(.+?)(?<=\\S)\\*(?![*\\w])", "<em>$1</em>");
        t = t.replaceAll("(?<![_\\w])_(?=\\S)(.+?)(?<=\\S)_(?![_\\w])", "<em>$1</em>");
        t = t.replaceAll("~~(?=\\S)(.+?)(?<=\\S)~~", "<del>$1</del>");
        t = t.replaceAll("\\\\([\\\\`*_{}\\[\\]()#+\\-.!|])", "$1");

        for (int k = kept.size() - 1; k >= 0; k--) {
            t = t.replace("\u0001" + k + "\u0002", kept.get(k));
        }
        return t;
    }

    /** Only the web and mail; the escaped text cannot hold a quote to break out with. */
    private static boolean safeTarget(String target) {
        String t = target.toLowerCase(Locale.ROOT);
        return t.startsWith("https://") || t.startsWith("http://") || t.startsWith("mailto:");
    }

    // --------------------------------------------------- word processor files

    private static byte[] entry(byte[] zip, String wanted) throws Exception {
        ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip));
        try {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                if (!e.getName().equals(wanted)) {
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] chunk = new byte[32768];
                int got;
                while ((got = in.read(chunk)) > 0) {
                    out.write(chunk, 0, got);
                    if (out.size() > MOST * 4) {
                        throw new java.io.IOException("too large");
                    }
                }
                return out.toByteArray();
            }
            return null;
        } finally {
            in.close();
        }
    }

    private static javax.xml.parsers.SAXParser parser() throws Exception {
        SAXParserFactory made = SAXParserFactory.newInstance();
        made.setNamespaceAware(false);
        return made.newSAXParser();
    }

    /**
     * The document of a word processor file. Paragraph styles named as
     * headings become headings, numbered paragraphs become list items, bold
     * and italic runs keep their weight, tables stay tables.
     */
    static String word(byte[] zip) throws Exception {
        byte[] xml = entry(zip, "word/document.xml");
        if (xml == null) {
            return null;
        }
        final java.util.HashMap<String, String> names = styles(entry(zip, "word/styles.xml"));
        final StringBuilder out = new StringBuilder();
        parser().parse(new ByteArrayInputStream(xml), new DefaultHandler() {
            final StringBuilder para = new StringBuilder();
            String style = "";
            boolean listed;
            boolean bold;
            boolean italic;
            boolean inText;
            boolean inList;
            boolean cellHasText;
            int tables;

            @Override
            public void startElement(String uri, String local, String name, Attributes at) {
                if ("w:p".equals(name)) {
                    para.setLength(0);
                    style = "";
                    listed = false;
                } else if ("w:pStyle".equals(name)) {
                    style = String.valueOf(at.getValue("w:val"));
                } else if ("w:numPr".equals(name)) {
                    listed = true;
                } else if ("w:r".equals(name)) {
                    bold = false;
                    italic = false;
                } else if ("w:b".equals(name)) {
                    bold = !"0".equals(at.getValue("w:val")) && !"false".equals(at.getValue("w:val"));
                } else if ("w:i".equals(name)) {
                    italic = !"0".equals(at.getValue("w:val"))
                        && !"false".equals(at.getValue("w:val"));
                } else if ("w:t".equals(name)) {
                    inText = true;
                    para.append(bold ? "<strong>" : "").append(italic ? "<em>" : "");
                } else if ("w:tab".equals(name)) {
                    para.append(' ');
                } else if ("w:br".equals(name)) {
                    para.append("<br>");
                } else if ("w:tbl".equals(name)) {
                    closeList();
                    if (tables++ == 0) {
                        out.append("<div class=wide><table>");
                    }
                } else if ("w:tr".equals(name)) {
                    out.append("<tr>");
                } else if ("w:tc".equals(name)) {
                    out.append("<td>");
                    cellHasText = false;
                }
            }

            @Override
            public void characters(char[] text, int from, int length) {
                if (inText) {
                    para.append(escaped(new String(text, from, length)));
                }
            }

            @Override
            public void endElement(String uri, String local, String name) {
                if ("w:t".equals(name)) {
                    inText = false;
                    para.append(italic ? "</em>" : "").append(bold ? "</strong>" : "");
                } else if ("w:p".equals(name)) {
                    String text = para.toString().replace("</strong><strong>", "")
                        .replace("</em><em>", "");
                    String named = names.containsKey(style) ? names.get(style) : style;
                    int level = heading(named);
                    if (tables > 0) {
                        if (text.length() > 0) {
                            if (cellHasText) {
                                out.append("<br>");
                            }
                            out.append(text);
                            cellHasText = true;
                        }
                    } else if (level > 0) {
                        closeList();
                        out.append("<h").append(level).append(" class=hd>").append(text)
                            .append("</h").append(level).append('>');
                    } else if (listed || named.toLowerCase(Locale.ROOT).startsWith("list")) {
                        if (!inList) {
                            out.append("<ul>");
                            inList = true;
                        }
                        out.append("<li>").append(text).append("</li>");
                    } else if (text.length() > 0) {
                        closeList();
                        out.append("<p>").append(text).append("</p>");
                    }
                } else if ("w:tc".equals(name)) {
                    out.append("</td>");
                } else if ("w:tr".equals(name)) {
                    out.append("</tr>");
                } else if ("w:tbl".equals(name)) {
                    if (--tables == 0) {
                        out.append("</table></div>");
                    }
                }
            }

            @Override
            public void endDocument() {
                closeList();
            }

            private void closeList() {
                if (inList) {
                    out.append("</ul>");
                    inList = false;
                }
            }
        });
        return out.toString();
    }

    /**
     * The names behind style identifiers. An identifier is whatever the
     * program that saved the file chose, often a number; the name of a
     * built-in style is kept in English whatever the program's language.
     */
    private static java.util.HashMap<String, String> styles(byte[] xml) throws Exception {
        final java.util.HashMap<String, String> names = new java.util.HashMap<String, String>();
        if (xml == null) {
            return names;
        }
        parser().parse(new ByteArrayInputStream(xml), new DefaultHandler() {
            String id;

            @Override
            public void startElement(String uri, String local, String name, Attributes at) {
                if ("w:style".equals(name)) {
                    id = at.getValue("w:styleId");
                } else if ("w:name".equals(name) && id != null) {
                    names.put(id, String.valueOf(at.getValue("w:val")));
                }
            }
        });
        return names;
    }

    private static final Pattern HEADING_STYLE = Pattern.compile("^heading(\\d)$");

    /** Heading level from a paragraph style name, or zero. */
    static int heading(String style) {
        String s = style == null ? "" : style.toLowerCase(Locale.ROOT).replace(" ", "");
        if (s.equals("title")) {
            return 2;
        }
        Matcher m = HEADING_STYLE.matcher(s);
        if (m.matches()) {
            /* Below the document's own title, which takes the second level. */
            return Math.min(6, Integer.parseInt(m.group(1)) + 2);
        }
        return 0;
    }

    /**
     * The document of an open office file: headings with their outline
     * level, paragraphs, list items, spans of text, spaces counted out.
     */
    static String open(byte[] zip) throws Exception {
        byte[] xml = entry(zip, "content.xml");
        if (xml == null) {
            return null;
        }
        final StringBuilder out = new StringBuilder();
        parser().parse(new ByteArrayInputStream(xml), new DefaultHandler() {
            final StringBuilder para = new StringBuilder();
            int depth;
            int level;
            int lists;
            int tables;
            boolean inBody;

            @Override
            public void startElement(String uri, String local, String name, Attributes at) {
                if ("office:text".equals(name)) {
                    inBody = true;
                } else if (!inBody) {
                    return;
                } else if ("text:p".equals(name) || "text:h".equals(name)) {
                    if (depth++ == 0) {
                        para.setLength(0);
                        level = "text:h".equals(name) ? parsed(at.getValue("text:outline-level")) : 0;
                    }
                } else if ("text:list".equals(name)) {
                    lists++;
                    out.append("<ul>");
                } else if ("text:list-item".equals(name)) {
                    out.append("<li>");
                } else if ("text:s".equals(name)) {
                    int n = parsed(at.getValue("text:c"));
                    for (int i = 0; i < Math.max(1, n); i++) {
                        para.append(' ');
                    }
                } else if ("text:tab".equals(name)) {
                    para.append(' ');
                } else if ("text:line-break".equals(name)) {
                    para.append("<br>");
                } else if ("table:table".equals(name)) {
                    tables++;
                    out.append("<div class=wide><table>");
                } else if ("table:table-row".equals(name)) {
                    out.append("<tr>");
                } else if ("table:table-cell".equals(name)) {
                    out.append("<td>");
                }
            }

            @Override
            public void characters(char[] text, int from, int length) {
                if (inBody && depth > 0) {
                    para.append(escaped(new String(text, from, length)));
                }
            }

            @Override
            public void endElement(String uri, String local, String name) {
                if ("office:text".equals(name)) {
                    inBody = false;
                } else if (!inBody) {
                    return;
                } else if ("text:p".equals(name) || "text:h".equals(name)) {
                    if (--depth == 0) {
                        String text = para.toString();
                        if (level > 0) {
                            int h = Math.min(6, level + 1);
                            out.append("<h").append(h).append(" class=hd>").append(text)
                                .append("</h").append(h).append('>');
                        } else if (lists > 0 || tables > 0) {
                            out.append(text);
                        } else if (text.trim().length() > 0) {
                            out.append("<p>").append(text).append("</p>");
                        }
                    }
                } else if ("text:list-item".equals(name)) {
                    out.append("</li>");
                } else if ("text:list".equals(name)) {
                    lists--;
                    out.append("</ul>");
                } else if ("table:table-cell".equals(name)) {
                    out.append("</td>");
                } else if ("table:table-row".equals(name)) {
                    out.append("</tr>");
                } else if ("table:table".equals(name)) {
                    tables--;
                    out.append("</table></div>");
                }
            }
        });
        return out.toString();
    }

    private static int parsed(String number) {
        try {
            return number == null ? 0 : Integer.parseInt(number.trim());
        } catch (NumberFormatException broken) {
            return 0;
        }
    }
}
