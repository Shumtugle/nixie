package io.github.shumtugle.nixie;

/**
 * Everything that has nothing to do with the page in front of you lives on a
 * page of its own. The browser opens it the way it opens any other address,
 * which is the whole joke: settings are a site.
 *
 * It talks back over its own scheme. No bridge object is handed to the web.
 */
public final class Page {

    private Page() {
    }

    private static String safe(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;");
    }

    public static String settings(String engine, String homeLine, int marks, int seen,
                                  int fetched,
                                  String clock, String today, int charge, int degrees,
                                  int sky, int lines,
                                  int fresh, int feeds, long read, java.util.List<String> from) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("settings")));

        b.append("<a class=head href='nixie:weather'><div class=now><span class=clock>")
            .append(safe(clock))
            .append("</span><span class=day>").append(safe(today)).append("</span></div>")
            .append("<div class=side><span class=warm>").append(mark(sky))
            .append(degrees == Sky.MISSING ? "&nbsp;" : (degrees + "&#176;"))
            .append("</span><span class=power><span class=percent>")
            .append(charge < 0 ? "&nbsp;" : (charge + "%"))
            .append("</span><span class=cell><span class=juice style='width:")
            .append(charge < 0 ? 0 : charge).append("%'></span></span></span></div></a>");

        /* The news stand apart from the doors, under the sky: a card with the
           count of what has come, where from, and when it was read. Not a
           headline in sight — this says whether to open, not what to think. */
        b.append("<a class=wire href='nixie:news'><span class=flock>")
            .append(sign("news", fresh == 0)).append("</span>")
            .append("<span class=two><span class=name>").append(safe(Words.s("news")))
            .append("</span><span class=host>");
        if (feeds == 0) {
            b.append(safe(Words.s("news_what")));
        } else {
            b.append(safe(Words.s("feeds_n"))).append(' ').append(feeds);
            if (read > 0) {
                b.append(" \u00B7 ").append(new java.text.SimpleDateFormat("HH:mm",
                    java.util.Locale.ROOT).format(new java.util.Date(read)));
            }
        }
        b.append("</span></span>");
        for (int i = 0; i < from.size() && i < 5; i++) {
            String host = from.get(i);
            b.append("<span class=seed>")
                .append(safe(host.length() > 0 ? host.substring(0, 1).toUpperCase() : "?"))
                .append("</span>");
        }
        b.append("<span class=count>").append(fresh > 0 ? String.valueOf(fresh) : "\u2014")
            .append("</span></a>");
        b.append(door("nixie:look", "look", Words.s("look"),
            Words.s("look_what"), false));
        b.append(door("nixie:marks", "marks", Words.s("bookmarks"),
            String.valueOf(marks), false));
        b.append(door("nixie:trail", "trail", Words.s("recent"),
            String.valueOf(seen), false));
        b.append(door("nixie:homes", "home", Words.s("home_pages"),
            homeLine, false));
        b.append(door("nixie:grabs", "parcel", Words.s("downloads"),
            fetched > 0 ? String.valueOf(fetched) : Words.s("downloads_what"), false));
        b.append(door("nixie:engines", "search", Words.s("search"), engine, false));
        b.append(door("nixie:tongue", "tongue", Words.s("language"),
            Words.filled() + " " + Words.s("of") + " " + Words.total(), false));
        b.append(door("nixie:bench", "bench", Words.s("bench"),
            Words.s("bench_what"), false));
        b.append(door("nixie:notes", "inside", Words.s("inside"),
            Words.s("inside_what"), false));
        b.append(door("nixie:carry", "carry", Words.s("carry"),
            Words.s("carry_what"), false));
        b.append(door("nixie:help", "help", Words.s("help"),
            Words.s("help_what"), false));

        b.append("</body></html>");
        return b.toString();
    }

    /** The marks of the settings rows, on the same grid as the drawn marks. */
    private static String sign(String kind, boolean quiet) {
        return sign(kind, quiet ? Tone.hex(Tone.faint()) : Tone.hex(Tone.onAccent()));
    }

    /** The same marks in a given ink: on a bare row they are drawn in the accent. */
    private static String sign(String kind, String ink) {
        StringBuilder b = new StringBuilder();
        b.append("<svg width=22 height=22 viewBox='0 0 24 24' fill=none stroke='")
            .append(ink).append("' stroke-width=2 stroke-linecap=round ")
            .append("stroke-linejoin=round>");
        if ("look".equals(kind)) {
            b.append("<path d='M12 3.6C12 3.6 6.2 10.1 6.2 13.7a5.8 5.8 0 0 0 11.6 0")
                .append("C17.8 10.1 12 3.6 12 3.6z'/>");
        } else if ("marks".equals(kind)) {
            b.append("<path d='M7 4h10v16l-5-4.8L7 20z'/>");
        } else if ("trail".equals(kind)) {
            b.append("<circle cx=12 cy=12 r=\"8\"/><path d='M12 7.4v5l3.4 2'/>");
        } else if ("search".equals(kind)) {
            b.append("<circle cx=11 cy=11 r=\"6.6\"/><path d='M15.9 15.9L20.3 20.3'/>");
        } else if ("tongue".equals(kind)) {
            b.append("<circle cx=12 cy=12 r=\"8\"/><path d='M4 12h16'/>")
                .append("<path d='M12 4a13 13 0 0 1 0 16a13 13 0 0 1 0-16'/>");
        } else if ("widget".equals(kind)) {
            b.append("<rect x=4 y=6.5 width=16 height=11 rx=\"3\"/>")
                .append("<circle cx=16.4 cy=14 r=\"1.4\"/>");
        } else if ("inside".equals(kind)) {
            b.append("<path d='M5 4h9l5 5v11H5z'/><path d='M8.5 12h7'/>")
                .append("<path d='M8.5 15.5h4'/>");
        } else if ("bench".equals(kind)) {
            b.append("<path d='M3 13h18'/><path d='M6 13v7'/><path d='M18 13v7'/>")
                .append("<path d='M9 10h6v3H9z'/>");
        } else if ("calm".equals(kind)) {
            b.append("<path d='M4 8h16'/><path d='M4 12h10'/><path d='M4 16h13'/>")
                .append("<path d='M17 6.5L21.5 11'/>");
        } else if ("site".equals(kind)) {
            b.append("<rect x=\"4\" y=\"6\" width=\"16\" height=\"12\" rx=\"2.5\"/>")
                .append("<path d='M4.4 7L12 13.2L19.6 7'/>");
        } else if ("source".equals(kind)) {
            b.append("<path d='M9 7.5L4.5 12L9 16.5'/><path d='M15 7.5L19.5 12L15 16.5'/>")
                .append("<path d='M13 6L11 18'/>");
        } else if ("weather".equals(kind)) {
            b.append("<path d='M7 15h9.5a3.8 3.8 0 0 0 .2-7.6 5.5 5.5 0 0 0-10.4 1.4")
                .append("A3.1 3.1 0 0 0 7 15z'/>");
        } else if ("media".equals(kind)) {
            b.append("<rect x=\"3.5\" y=\"5\" width=\"17\" height=\"14\" rx=\"3\"/>")
                .append("<path d='M10 9.2v5.6l4.6-2.8z'/>");
        } else if ("video".equals(kind)) {
            b.append("<rect x=\"3\" y=\"6.5\" width=\"12.5\" height=\"11\" rx=\"2.5\"/>")
                .append("<path d='M15.5 10.5l5-3v9l-5-3'/>");
        } else if ("audio".equals(kind)) {
            b.append("<circle cx=\"8\" cy=\"17\" r=\"2.6\"/>")
                .append("<circle cx=\"16\" cy=\"15\" r=\"2.6\"/>")
                .append("<path d='M10.6 17V6.5l8-1.8V15'/>");
        } else if ("stream".equals(kind)) {
            b.append("<circle cx=\"12\" cy=\"12\" r=\"1.6\"/>")
                .append("<path d='M8.2 8.2a5.4 5.4 0 0 0 0 7.6'/>")
                .append("<path d='M15.8 8.2a5.4 5.4 0 0 1 0 7.6'/>")
                .append("<path d='M5.2 5.2a9.6 9.6 0 0 0 0 13.6'/>")
                .append("<path d='M18.8 5.2a9.6 9.6 0 0 1 0 13.6'/>");
        } else if ("playlist".equals(kind)) {
            b.append("<path d='M4 6.5h12'/><path d='M4 11h12'/><path d='M4 15.5h6'/>")
                .append("<path d='M14.5 14v6l5-3z'/>");
        } else if ("player".equals(kind)) {
            b.append("<rect x=\"3.5\" y=\"4.5\" width=\"17\" height=\"15\" rx=\"2.5\"/>")
                .append("<path d='M3.5 8.5h17'/><path d='M10.5 11.5v5l4-2.5z'/>");
        } else if ("cookies".equals(kind)) {
            b.append("<circle cx=\"12\" cy=\"12\" r=\"8.5\"/>")
                .append("<circle cx=\"9.5\" cy=\"9.5\" r=\"1\"/>")
                .append("<circle cx=\"14.5\" cy=\"13\" r=\"1\"/>")
                .append("<circle cx=\"10\" cy=\"15\" r=\"1\"/>");
        } else if ("storage".equals(kind)) {
            b.append("<ellipse cx=\"12\" cy=\"6.5\" rx=\"7\" ry=\"2.5\"/>")
                .append("<path d='M5 6.5v11c0 1.4 3.1 2.5 7 2.5s7-1.1 7-2.5v-11'/>")
                .append("<path d='M5 12c0 1.4 3.1 2.5 7 2.5s7-1.1 7-2.5'/>");
        } else if ("help".equals(kind)) {
            b.append("<circle cx=\"12\" cy=\"12\" r=\"8.5\"/>")
                .append("<path d='M9.7 9.6a2.4 2.4 0 1 1 3.3 2.2c-.7.3-1 .8-1 1.5v.5'/>")
                .append("<path d='M12 16.6h.01'/>");
        } else if ("home".equals(kind)) {
            b.append("<path d='M4 10.5 12 4l8 6.5'/>")
                .append("<path d='M6.5 9.5V19a1 1 0 0 0 1 1h9a1 1 0 0 0 1-1V9.5'/>")
                .append("<path d='M10 20v-5h4v5'/>");
        } else if ("news".equals(kind)) {
            b.append("<path d='M5 5.5h11v13H6.5A1.5 1.5 0 0 1 5 17z'/>")
                .append("<path d='M16 9h3v8.5a1.5 1.5 0 0 1-3 0'/>")
                .append("<path d='M8 9h5'/><path d='M8 12h5'/><path d='M8 15h3'/>");
        } else if ("carry".equals(kind)) {
            b.append("<path d='M4 8.5h13'/><path d='M13.5 5l3.5 3.5-3.5 3.5'/>")
                .append("<path d='M20 15.5H7'/><path d='M10.5 12L7 15.5l3.5 3.5'/>");
        } else if ("parcel".equals(kind)) {
            b.append("<path d='M12 4v10'/><path d='M8 10.5l4 4 4-4'/>")
                .append("<path d='M4.5 15v3.5a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5V15'/>");
        } else if ("picture".equals(kind)) {
            b.append("<rect x=\"3.5\" y=\"5\" width=\"17\" height=\"14\" rx=\"2.5\"/>")
                .append("<path d='M5.5 17l4.5-5 3.5 3.5 2-2 3 3.5'/>")
                .append("<circle cx=\"15.5\" cy=\"9.5\" r=\"1.4\"/>");
        } else if ("box".equals(kind)) {
            b.append("<path d='M4 8.5h16v10a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5z'/>")
                .append("<path d='M3.5 5h17v3.5h-17z'/><path d='M10 12h4'/>");
        } else if ("log".equals(kind)) {
            b.append("<path d='M5 7h14'/><path d='M5 12h9'/><path d='M5 17h12'/>");
        } else {
            b.append("<path d='M7 3.6h7l4 4v12.8H7z'/><path d='M14 3.6v4h4'/>");
        }
        return b.append("</svg>").toString();
    }

    /** A row of the settings page: mark, name, and what it stands at now. */
    private static String door(String where, String kind, String name, String under,
                               boolean quiet) {
        StringBuilder b = new StringBuilder();
        b.append("<a class=card href='").append(where).append("'><span class=plate")
            .append(quiet ? " pale" : "").append(">")
            .append(sign(kind, quiet))
            .append("</span><span class=two><span class=name>").append(safe(name))
            .append("</span><span class=host>").append(safe(under))
            .append("</span></span></a>");
        return b.toString();
    }

    /**
     * The bench. Things that belong to nobody's ordinary day: what a site
     * asked of the phone, and a page stripped of the tricks that hold the
     * eye. They are not hidden because they are dangerous, but because a door
     * in the hall should lead somewhere everyone goes.
     */
    public static String bench(String host, boolean calm, boolean wipe, int marked,
                               boolean translator, boolean proving) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("bench")));
        b.append(door("nixie:site", "site", Words.s("site"),
            (host.length() > 0 ? host + " \u00B7 " : "") + Words.s("site_what"), false));
        b.append(door("nixie:media", "media", Words.s("media"),
            (host.length() > 0 ? host + " \u00B7 " : "") + Words.s("media_what"), false));
        b.append(door("nixie:calm", "calm", Words.s("calm"),
            (calm ? Words.s("on") : Words.s("off")) + " \u00B7 " + Words.s("calm_what"),
            false));
        /* The door says what is actually set: the wipe, or how many sites
           have a state of their own, or nothing at all. */
        String jar = wipe ? Words.s("wipe_exit")
            : (marked > 0 ? String.valueOf(marked) : Words.s("off"));
        b.append(door("nixie:jar", "cookies", Words.s("cookies"),
            jar + " \u00B7 " + Words.s("jar_what"), false));
        /* Translation is someone else's work: the bench only says whether
           anyone is there to do it. */
        b.append("<h2>").append(safe(Words.s("translation"))).append("</h2>");
        b.append("<p class=quietline>")
            .append(safe(Words.s(translator ? "translator_here" : "translator_none")))
            .append("</p>");
        b.append("<div class=acts>")
            .append("<a class='pill").append(proving ? " go" : "")
            .append("' href='nixie:proving?v=on'>").append(safe(Words.s("on"))).append("</a>")
            .append("<a class='pill").append(proving ? "" : " go")
            .append("' href='nixie:proving?v=off'>").append(safe(Words.s("off"))).append("</a>")
            .append("</div><p class=quietline>").append(safe(Words.s("proving_what")))
            .append("</p>");

        /* Everything on the bench, back as it was: the two switches off, the
           cookie lists and the record of what sites asked for emptied. */
        b.append("<div class=acts style='margin-top:22px'>")
            .append(twice("bench", "nixie:benchreset", Words.s("reset"),
                Words.s("reset_sure"), false))
            .append("</div><p class=quietline>").append(safe(Words.s("reset_what")))
            .append("</p>");
        return b.append("</body></html>").toString();
    }

    /**
     * Cookies: the site in front and its three states, the one switch for
     * the wipe at exit, and the sites that are not usual. Nothing on this
     * page is on until it is pressed.
     */
    public static String jar(String host, int mode, boolean wipe, boolean others,
                             java.util.Set<String> kept, java.util.Set<String> session,
                             java.util.Set<String> out, java.util.List<String[]> cookies) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("cookies"), ".say{font-size:14px;line-height:1.5;margin:10px 2px 0;"
            + "color:" + Tone.hex(Tone.faint()) + "}"
            + ".row{display:flex;align-items:center;gap:10px}"
            + ".row .grow{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;"
            + "white-space:nowrap}"
            + ".crumb .name{font-family:monospace;font-size:14px}"
            + ".crumbs{font-family:monospace;overflow-wrap:anywhere;white-space:normal;"
            + "display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;"
            + "overflow:hidden}"
            + "input.find{margin:0 0 12px}"));
        if (host.length() > 0) {
            b.append("<h2>").append(safe(host)).append("</h2><div class=acts>")
                .append(state(host, Jar.USUAL, mode, Words.s("as_usual")))
                .append(state(host, Jar.KEPT, mode, Words.s("kept_site")))
                .append(state(host, Jar.SESSION, mode, Words.s("session_site")))
                .append(state(host, Jar.OUT, mode, Words.s("out_site")))
                .append("</div><p class=say>")
                .append(safe(Words.s(mode == Jar.KEPT ? "kept_what"
                    : mode == Jar.OUT ? "out_what"
                    : mode == Jar.SESSION ? "session_what" : "usual_what")))
                .append("</p>");
        }
        /* The switch says what it does, not "on" and "off": both halves of a
           thing that either wipes or does not are written out. */
        /* The cookies a page hands to whoever it borrowed a picture or a
           button from: the way a shelf looked at once follows the reader for
           weeks. */
        b.append("<h2>").append(safe(Words.s("others_cookies"))).append("</h2><div class=acts>")
            .append("<a class='pill").append(others ? " go" : "")
            .append("' href='nixie:jarothers?v=on'>").append(safe(Words.s("others_out")))
            .append("</a>")
            .append("<a class='pill").append(others ? "" : " go")
            .append("' href='nixie:jarothers?v=off'>").append(safe(Words.s("others_in")))
            .append("</a>")
            .append("</div><p class=say>").append(safe(Words.s("others_what"))).append("</p>");
        b.append("<h2>").append(safe(Words.s("every_site"))).append("</h2><div class=acts>")
            .append("<a class='pill").append(wipe ? " go" : "")
            .append("' href='nixie:jarwipe?v=on'>").append(safe(Words.s("wipe_exit")))
            .append("</a>")
            .append("<a class='pill").append(wipe ? "" : " go")
            .append("' href='nixie:jarwipe?v=off'>").append(safe(Words.s("wipe_never")))
            .append("</a>")
            .append("</div><p class=say>").append(safe(Words.s("wipe_what"))).append("</p>");
        /* The jar of the site in front, opened: what it calls you, where it
           keeps that name, and how long the answer is. A press copies the
           whole value — a token cut in half is worse than none. */
        if (host.length() > 0) {
            b.append("<h2>").append(safe(Words.s("site_cookies"))).append(" \u00B7 ")
                .append(cookies.size()).append("</h2>");
            if (cookies.isEmpty()) {
                b.append("<p class=say>").append(safe(Words.s("no_cookies"))).append("</p>");
            } else {
                b.append("<p class=say>").append(safe(Words.s("cookie_tap"))).append("</p>");
                b.append("<input class=find id=cq placeholder='")
                    .append(safe(Words.s("find"))).append("'>");
                for (int i = 0; i < cookies.size(); i++) {
                    String[] one = cookies.get(i);
                    b.append("<div class='row crumb' data-text='").append(safe(one[0] + " "
                        + one[1])).append("'><a class='card grow' href='nixie:jarcopy?n=")
                        .append(android.net.Uri.encode(one[0])).append("'>")
                        .append("<span class=two><span class=name>").append(safe(one[0]))
                        .append("</span><span class='host crumbs'>").append(safe(one[1]))
                        .append("</span><span class=host>").append(safe(one[2])).append("</span>")
                        .append("</span></a><a class=drop href='nixie:jarone?n=")
                        .append(android.net.Uri.encode(one[0])).append("'>&#215;</a></div>");
                }
                b.append("<script>(function(){").append(fuzzy())
                    .append("sift(document.getElementById('cq'),")
                    .append("document.querySelectorAll('.crumb'))})()</script>");
            }
        }
        listed(b, Words.s("kept_list"), kept);
        listed(b, Words.s("session_list"), session);
        listed(b, Words.s("out_list"), out);
        return b.append("</body></html>").toString();
    }

    private static String state(String host, int which, int mode, String word) {
        return "<a class='pill" + (which == mode ? " go" : "") + "' href='nixie:jarmode?h="
            + android.net.Uri.encode(host) + "&m=" + which + "'>" + safe(word) + "</a>";
    }

    /** The sites that are not usual, each with the way back to usual. */
    private static void listed(StringBuilder b, String name, java.util.Set<String> hosts) {
        if (hosts.isEmpty()) {
            return;
        }
        b.append("<h2>").append(safe(name)).append("</h2>");
        for (String host : hosts) {
            b.append("<div class='day2 row'><span class='when grow'>").append(safe(host))
                .append("</span><a class=drop href='nixie:jarmode?h=")
                .append(android.net.Uri.encode(host)).append("&m=0'>&#215;</a></div>");
        }
    }

    /**
     * What plays on the page, in the order its sources are trusted: what
     * stands in the page, what the page asked the network for, what it links
     * to, what it says about itself. Every find is a card with its actions
     * under it, and only the actions that can work are offered: a temporary
     * address cannot be kept, a protected stream promises no file.
     */
    public static String media(String host, java.util.ArrayList<Reel.Find> finds,
                               boolean reading) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("media"), reels()));
        b.append("<p class=quietline>").append(safe(host));
        if (reading) {
            b.append(" \u00B7 ").append(safe(Words.s("wait")));
        }
        b.append("</p>");
        if (finds.isEmpty()) {
            b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
                .append(safe(Words.s("nothing_plays"))).append("</p></body></html>");
            return b.toString();
        }
        int[] order = {Reel.ON_PAGE, Reel.ASKED, Reel.LINKED, Reel.DESCRIBED};
        String[] heads = {"on_page", "asked_net", "linked", "described"};
        int rank = 0;
        for (int k = 0; k < order.length; k++) {
            boolean any = false;
            for (int i = 0; i < finds.size(); i++) {
                Reel.Find f = finds.get(i);
                if (f.from != order[k]) {
                    continue;
                }
                if (!any) {
                    b.append("<h2>").append(safe(Words.s(heads[k]))).append("</h2>");
                    any = true;
                }
                b.append(reel(f, rank++));
            }
        }
        return b.append("</body></html>").toString();
    }

    private static final String[] KIND_SIGNS = {"video", "audio", "stream", "playlist", "player"};

    private static String reel(Reel.Find f, int rank) {
        StringBuilder b = new StringBuilder();
        b.append(rise(rank)).append("<div class=reel>");
        String title = f.title.length() > 0 ? f.title : Words.s("untitled");
        StringBuilder line = new StringBuilder();
        String where = f.held || f.fleeting ? "" : host(f.url);
        if (where.length() > 0) {
            line.append(where).append(" \u00B7 ");
        }
        line.append(Words.s(KIND_SIGNS[f.kind]));
        if (f.seconds > 0) {
            line.append(" \u00B7 ").append(clock(f.seconds));
        }
        if (f.versions > 1) {
            line.append(" \u00B7 ").append(Words.s("versions_n")).append(" ").append(f.versions);
        }
        if (!f.entries.isEmpty()) {
            line.append(" \u00B7 ").append(Words.s("entries_n")).append(" ")
                .append(f.entries.size());
        }
        b.append("<div class=rtop><span class=plate>").append(sign(KIND_SIGNS[f.kind], false))
            .append("</span><span class=two><span class=name>").append(safe(title))
            .append("</span><span class=host>").append(safe(line.toString()))
            .append("</span></span></div>");

        if (f.playing || f.live || f.guarded) {
            b.append("<div class=tags>");
            if (f.playing) {
                b.append("<span class='tag hot'>").append(safe(Words.s("playing"))).append("</span>");
            }
            if (f.live) {
                b.append("<span class='tag hot'>").append(safe(Words.s("live"))).append("</span>");
            }
            if (f.guarded) {
                b.append("<span class=tag>").append(safe(Words.s("guarded"))).append("</span>");
            }
            b.append("</div>");
        }
        if (f.held) {
            b.append("<p class=note>").append(safe(Words.s("no_address"))).append("</p>");
        } else if (f.fleeting) {
            b.append("<p class=note>").append(safe(Words.s("fleeting"))).append("</p>");
        }

        chipRow(b, Words.s("other_versions"), f.others);
        chipRow(b, Words.s("subtitles"), f.texts);

        if (!f.entries.isEmpty()) {
            b.append("<div class=entries>");
            for (int i = 0; i < f.entries.size(); i++) {
                String[] e = f.entries.get(i);
                b.append("<a class=entry href='nixie:reel?do=play&u=")
                    .append(android.net.Uri.encode(e[0])).append("&t=")
                    .append(android.net.Uri.encode(Reel.typeOf(e[0], Reel.AUDIO)))
                    .append("'><span class=eno>").append(i + 1)
                    .append("</span><span class=ename>").append(safe(e[1]))
                    .append("</span></a>");
            }
            b.append("</div>");
        }

        if (!f.held && !f.fleeting && f.url.startsWith("http")) {
            String u = android.net.Uri.encode(f.url);
            String t = android.net.Uri.encode(Reel.typeOf(f.url, f.kind));
            b.append("<div class=acts>");
            boolean file = f.kind == Reel.VIDEO || f.kind == Reel.AUDIO;
            if (file || f.kind == Reel.PLAYER) {
                b.append(act("open", u, t, Words.s("open"), true));
            }
            if (f.kind != Reel.PLAYER && !f.guarded) {
                b.append(act("app", u, t, Words.s("open_app"), !file));
            }
            b.append(act("copy", u, t, Words.s("copy_link"), false));
            if (file && !f.live) {
                b.append(act("save", u, t, Words.s("save"), false));
            }
            b.append("</div>");
        }
        return b.append("</div></div>").toString();
    }

    private static String act(String what, String url, String type, String word, boolean main) {
        return "<a class='pill" + (main ? " go" : "") + "' href='nixie:reel?do=" + what
            + "&u=" + url + "&t=" + type + "'>" + safe(word) + "</a>";
    }

    /** Small capsules under a find; each one copies its own address. */
    private static void chipRow(StringBuilder b, String name,
                                java.util.ArrayList<String[]> list) {
        if (list.isEmpty()) {
            return;
        }
        b.append("<div class=chips><span class=clab>").append(safe(name)).append("</span>");
        for (int i = 0; i < list.size(); i++) {
            b.append("<a class=chip href='nixie:reel?do=copy&u=")
                .append(android.net.Uri.encode(list.get(i)[0])).append("'>")
                .append(safe(list.get(i)[1])).append("</a>");
        }
        b.append("</div>");
    }

    /** A length in the form a clock shows it; no words, so no translation. */
    private static String clock(int seconds) {
        int h = seconds / 3600;
        int m = seconds / 60 % 60;
        int s = seconds % 60;
        String tail = (s < 10 ? "0" : "") + s;
        if (h > 0) {
            return h + ":" + (m < 10 ? "0" : "") + m + ":" + tail;
        }
        return m + ":" + tail;
    }

    private static String reels() {
        String on = Tone.hex(Tone.onSurface());
        String faint = Tone.hex(Tone.faint());
        String hair = Tone.hex(Tone.containerHigh());
        StringBuilder b = new StringBuilder();
        b.append(".part{opacity:0;transform:translateY(14px);")
            .append("animation:part 460ms cubic-bezier(.2,0,0,1) forwards}")
            .append("@keyframes part{to{opacity:1;transform:translateY(0)}}")
            .append(".reel{border-radius:30px;padding:16px 18px 16px;margin-bottom:10px;")
            .append("background:").append(Tone.hex(Tone.container())).append("}")
            .append(".rtop{display:flex;align-items:center;gap:14px}")
            .append(".tags{display:flex;flex-wrap:wrap;gap:6px;margin-top:12px}")
            .append(".tag{font-size:12px;padding:4px 12px;border-radius:999px;background:")
            .append(hair).append(";color:").append(Tone.hex(Tone.onVariant())).append("}")
            .append(".tag.hot{background:").append(Tone.hex(Tone.primary()))
            .append(";color:").append(Tone.hex(Tone.onAccent())).append("}")
            .append(".note{font-size:13px;margin:12px 0 0;color:").append(faint).append("}")
            .append(".reel .chips{display:flex;flex-wrap:wrap;gap:6px;align-items:center;")
            .append("margin-top:12px}")
            .append(".clab{font-size:12px;margin-right:4px;color:").append(faint).append("}")
            .append("a.chip{text-decoration:none;font-size:13px;padding:6px 13px;")
            .append("border-radius:999px;background:").append(hair)
            .append(";color:").append(on).append("}")
            .append(".entries{margin-top:12px;border-top:.5px solid ").append(hair).append("}")
            .append("a.entry{display:flex;gap:12px;align-items:baseline;padding:9px 2px;")
            .append("text-decoration:none;font-size:15px;color:").append(on)
            .append(";border-bottom:.5px solid ").append(hair).append("}")
            .append(".eno{width:22px;flex:none;text-align:right;font-size:12px;color:")
            .append(faint).append("}")
            .append(".ename{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;")
            .append("white-space:nowrap}")
            .append(".reel .acts{margin:4px 0 0}")
            .append(".reel a.pill{padding:10px 18px;font-size:15px;margin:10px 8px 0 0;")
            .append("border-radius:999px}");
        return b.toString();
    }

    /**
     * What the thing is made of, and what it has been doing. Two short pages
     * that were always opened one after the other, so they are one page.
     */
    public static String notice(String text, String log, String fall) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("inside")));
        b.append(door("nixie:source", "source", Words.s("source"),
            Words.s("as_sent"), false));

        /* A fall kept from an earlier run stands first: it is the one thing
           here that cannot be seen again by trying once more. */
        if (fall != null && fall.length() > 0) {
            b.append("<h2>").append(safe(Words.s("last_fall"))).append("</h2>");
            b.append("<div class=acts>")
                .append("<a class='pill go' href='nixie:keep'>").append(safe(Words.s("save")))
                .append("</a><a class=pill href='nixie:copy'>").append(safe(Words.s("copy")))
                .append("</a><a class=pill href='nixie:unfall'>").append(safe(Words.s("clear")))
                .append("</a></div>");
            b.append("<pre class=log>").append(safe(fall)).append("</pre>");
        }

        b.append("<h2>").append(safe(Words.s("log"))).append("</h2>");
        b.append("<div class=acts>")
            .append("<a class='pill go' href='nixie:keep'>").append(safe(Words.s("save")))
            .append("</a><a class=pill href='nixie:copy'>").append(safe(Words.s("copy")))
            .append("</a><a class=pill href='nixie:wipe'>").append(safe(Words.s("clear")))
            .append("</a></div>");
        b.append("<pre class=log>").append(safe(log)).append("</pre>");

        /* The notices go in the cellar. They are read once in a lifetime and
           must be there when that once comes. */
        b.append("<h2>").append(safe(Words.s("licenses"))).append("</h2>");
        b.append("<pre class=fine>").append(safe(text)).append("</pre>");
        return b.append("</body></html>").toString();
    }

    /** The form: the English on the left, your word under it, counted as you fill. */
    public static String words() {
        int filled = Words.filled();
        int total = Words.total();
        String accent = Tone.hex(Tone.primary());
        StringBuilder rules = new StringBuilder();
        rules.append(chips())
            .append(".kit{background:").append(Tone.hex(Tone.container()))
            .append(";border-radius:28px;padding:18px 18px 8px;margin:0 0 22px}")
            .append(".count{display:flex;align-items:baseline;gap:8px;margin:0 2px 10px}")
            .append(".count b{font-size:30px;font-weight:500;color:")
            .append(Tone.hex(Tone.onSurface())).append("}")
            .append(".count span{font-size:15px;color:").append(Tone.hex(Tone.faint())).append("}")
            .append(".fill{height:4px;border-radius:2px;margin:0 2px 18px;background:")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append(".fill i{display:block;height:100%;border-radius:2px;background:")
            .append(accent).append("}")
            .append(".kit .acts{margin:12px 0 8px}")
            .append(".kit .rule{height:1px;margin:6px 2px 4px;background:")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append(".acts.quiet a.pill:not(.go){background:transparent;color:")
            .append(Tone.hex(Tone.faint())).append(";padding-left:4px}")
            .append(".only-empty .wf[data-empty='0']{display:none}")
            /* The floating capsule: pinned regardless of the lift every
               direct child gets above the glow. */
            .append("#keepnow{position:fixed!important;right:16px;bottom:16px;z-index:5;")
            .append("display:none;box-shadow:0 6px 18px rgba(0,0,0,.35)}")
            .append("#keepnow.shown{display:inline-flex}");

        String save = "var q='nixie:words?name='+encodeURIComponent("
            + "document.getElementById('name').value);"
            + "var k=" + keys() + ";"
            + "for(var i=0;i<k.length;i++){q+='&'+k[i]+'='+encodeURIComponent("
            + "document.getElementById(k[i]).value)}location.href=q";

        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("language"), rules.toString()));

        /* Everything that acts on the module stands together at the top: how
           far it is filled, its name, the file it travels in, and saving. */
        b.append("<div class=kit>")
            .append("<div class=count><b>").append(filled).append("</b><span>")
            .append(safe(Words.s("of"))).append(' ').append(total).append("</span></div>")
            .append("<div class=fill><i style='width:")
            .append(total == 0 ? 0 : Math.round(100f * filled / total)).append("%'></i></div>")
            .append("<label>").append(safe(Words.s("module_name"))).append("</label>")
            .append("<input id=name value='").append(safe(Words.name())).append("'>")
            /* The file the module travels in; then the form itself; then the
               way back to English, which asks before it forgets. */
            .append("<div class=acts>")
            .append("<a class=pill href='nixie:import'>").append(safe(Words.s("import")))
            .append("</a><a class=pill href='nixie:export'>").append(safe(Words.s("export")))
            .append("</a></div><div class=rule></div><div class=acts>")
            .append("<a class='pill go' href='javascript:void(0)' onclick=\"")
            .append(save).append("\">").append(safe(Words.s("save"))).append("</a>")
            .append("</div><div class='acts quiet'>")
            .append(twice("english", "nixie:english", Words.s("use_english"),
                Words.s("use_english") + "?", false))
            .append("</div></div>");

        b.append("<div class=chips>")
            .append("<a class='chip on' id=showall href='javascript:void(0)'>")
            .append(safe(Words.s("all"))).append(" <span class=num>").append(total)
            .append("</span></a>")
            .append("<a class=chip id=showempty href='javascript:void(0)'>")
            .append(safe(Words.s("unfilled"))).append(" <span class=num id=left>")
            .append(total - filled).append("</span></a></div>");

        for (int i = 0; i < Words.IDS.length; i++) {
            String id = Words.IDS[i];
            String mine = Words.mine(id);
            b.append("<div class=wf data-empty='").append(mine.length() == 0 ? 1 : 0).append("'>")
                .append("<label>").append(safe(Words.en(id))).append("</label>")
                .append("<input id='w_").append(id).append("' value='")
                .append(safe(mine)).append("'></div>");
        }

        b.append("<a class='pill go' id=keepnow href='javascript:void(0)' onclick=\"")
            .append(save).append("\">").append(safe(Words.s("save"))).append("</a>");

        b.append("<script>(function(){")
            .append("var all=document.getElementById('showall'),")
            .append("empty=document.getElementById('showempty'),")
            .append("left=document.getElementById('left'),")
            .append("keep=document.getElementById('keepnow');")
            .append("all.onclick=function(){document.body.classList.remove('only-empty');")
            .append("all.className='chip on';empty.className='chip'};")
            .append("empty.onclick=function(){document.body.classList.add('only-empty');")
            .append("empty.className='chip on';all.className='chip'};")
            .append("document.addEventListener('input',function(e){")
            .append("keep.className='pill go shown';")
            .append("var w=e.target.parentNode;if(!w||w.className!=='wf')return;")
            .append("w.setAttribute('data-empty',e.target.value.trim()?'0':'1');")
            .append("left.textContent=document.querySelectorAll(\".wf[data-empty='1']\")")
            .append(".length})})()</script>");
        b.append("</body></html>");
        return b.toString();
    }

    /**
     * The engines, shown the way tabs are shown: a plate, a name, a host. The
     * names live in a file in the package, never in the source.
     */
    public static String engines(java.util.ArrayList<String[]> list, String current,
                                 String search) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("search")));
        for (int i = 0; i < list.size(); i++) {
            String name = list.get(i)[0];
            String pattern = list.get(i)[1];
            boolean here = pattern.equals(current);
            b.append("<a class='card").append(here ? " here" : "")
                .append("' href='nixie:pick?i=").append(i)
                .append("'><span class=plate>").append(safe(name.substring(0, 1)))
                .append("</span><span class=two><span class=name>").append(safe(name))
                .append("</span><span class=host>").append(safe(host(pattern)))
                .append("</span></span></a>");
        }
        b.append("<h2>").append(safe(Words.en("module_name"))).append("</h2>");
        b.append("<input id=engine value='").append(safe(search)).append("'>");
        b.append("<div><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("location.href='nixie:engine?t='+encodeURIComponent(")
            .append("document.getElementById('engine').value)\">").append(safe(Words.s("save")))
            .append("</a></div>");
        b.append("</body></html>");
        return b.toString();
    }

    /** The marks, with a row of shelves over them. */
    public static String marks(java.util.ArrayList<String[]> list,
                               java.util.ArrayList<String[]> shelves,
                               String standing, int total) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("bookmarks"), chips()));
        b.append("<div class=chips>");
        b.append("<a class='chip").append(standing.length() == 0 ? " on" : "")
            .append("' href='nixie:shelf?s='>").append(safe(Words.s("all")))
            .append(" <span class=num>").append(total).append("</span></a>");
        for (int i = 0; i < shelves.size(); i++) {
            String name = shelves.get(i)[0];
            b.append("<a class='chip").append(name.equals(standing) ? " on" : "")
                .append("' href='nixie:shelf?s=").append(android.net.Uri.encode(name))
                .append("'>").append(safe(name)).append("</a>");
        }
        b.append("<a class='chip quiet' href='nixie:shelves'>+</a>");
        b.append("</div>");
        b.append(rows(list, true));
        b.append("</body></html>");
        return b.toString();
    }

    /** The shelves themselves: a name, the words, and room for one more. */
    public static String shelves(java.util.ArrayList<String[]> shelves) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("shelves"), chips()));
        for (int i = 0; i < shelves.size(); i++) {
            String name = shelves.get(i)[0];
            String words = shelves.get(i)[1];
            b.append("<label>").append(safe(name)).append("</label>");
            b.append("<div class=row><input id='w").append(i).append("' value='")
                .append(safe(words)).append("'>")
                .append("<a class=drop href='nixie:unshelf?n=")
                .append(android.net.Uri.encode(name)).append("'>&#215;</a></div>");
            b.append("<div><a class='pill go' href='javascript:void(0)' onclick=\"")
                .append("location.href='nixie:build?n=")
                .append(android.net.Uri.encode(name))
                .append("&w='+encodeURIComponent(document.getElementById('w").append(i)
                .append("').value)\">").append(safe(Words.s("save"))).append("</a></div>");
        }
        b.append("<h2>").append(safe(Words.s("new_shelf"))).append("</h2>");
        b.append("<label>").append(safe(Words.s("name"))).append("</label>")
            .append("<input id=nn value=''>");
        b.append("<label>").append(safe(Words.s("words"))).append("</label>")
            .append("<input id=ww value=''>");
        b.append("<div><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("location.href='nixie:build?n='+encodeURIComponent(nn.value)")
            .append("+'&w='+encodeURIComponent(ww.value)\">")
            .append(safe(Words.s("save"))).append("</a></div>");
        b.append("</body></html>");
        return b.toString();
    }

    private static String chips() {
        StringBuilder b = new StringBuilder();
        b.append(".chips{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:16px}")
            .append("a.chip{text-decoration:none;font-size:15px;padding:10px 18px;")
            .append("border-radius:20px;border:1px solid ").append(Tone.hex(Tone.outline()))
            .append(";color:").append(Tone.hex(Tone.onSurface())).append(";background:")
            .append(Tone.hex(Tone.container())).append("}")
            .append("a.chip.on{background:").append(Tone.hex(Tone.primary()))
            .append(";color:").append(Tone.hex(Tone.onAccent())).append(";border-color:")
            .append(Tone.hex(Tone.primary())).append("}")
            .append("a.chip.quiet{color:").append(Tone.hex(Tone.faint())).append("}")
            .append(".num{opacity:.6;font-size:13px}");
        return b.toString();
    }

    /** A list of addresses in the shape of the tab list: plate, name, host. */
    public static String cards(String title, java.util.ArrayList<String[]> list,
                               boolean droppable) {
        return head(title) + rows(list, droppable) + "</body></html>";
    }

    private static String rows(java.util.ArrayList<String[]> list, boolean droppable) {
        StringBuilder b = new StringBuilder();
        if (list.isEmpty()) {
            b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
                .append(safe(Words.s("none"))).append("</p>");
        }
        for (int i = 0; i < list.size(); i++) {
            String url = list.get(i)[0];
            String name = list.get(i)[1];
            if (name == null || name.length() == 0) {
                name = url;
            }
            String where = host(url);
            String face = list.get(i).length > 2 ? list.get(i)[2] : "";
            b.append("<div class=row><a class=card href='").append(safe(url)).append("'>")
                .append(face.length() > 0
                    ? "<img class=face src='" + face + "'>"
                    : "<span class=plate>"
                        + safe(where.length() > 0 ? where.substring(0, 1) : "?")
                        + "</span>")
                .append("<span class=two><span class=name>").append(safe(name))
                .append("</span><span class=host>").append(safe(where))
                .append("</span></span></a>");
            if (droppable) {
                b.append("<a class=drop href='nixie:unmark?u=")
                    .append(android.net.Uri.encode(url)).append("'>&#215;</a>");
            } else {
                /* A page already among the bookmarks wears its mark lit, so
                   the row itself answers what a pressed mark did. */
                boolean marked = list.get(i).length > 3 && "marked".equals(list.get(i)[3]);
                b.append("<a class='drop").append(marked ? " on" : "")
                    .append("' href='nixie:keepmark?u=")
                    .append(android.net.Uri.encode(url)).append("'>")
                    .append(sign("marks", marked ? Tone.hex(Tone.onAccent())
                        : Tone.hex(Tone.faint()))).append("</a>")
                    .append("<a class=drop href='nixie:forget?u=")
                    .append(android.net.Uri.encode(url)).append("'>&#215;</a>");
            }
            b.append("</div>");
        }
        return b.toString();
    }

    /**
     * The sky as a drawn mark: sun, cloud, fog, rain, snow, storm. Two units
     * of stroke on a grid of twenty four, the same rule every drawn mark keeps.
     */
    private static String mark(int sky) {
        if (sky < 0) {
            return "";
        }
        String ink = Tone.hex(Tone.primary());
        StringBuilder b = new StringBuilder();
        b.append("<svg width=26 height=26 viewBox='0 0 24 24' fill=none stroke='")
            .append(ink).append("' stroke-width=2 stroke-linecap=round ")
            .append("stroke-linejoin=round style='vertical-align:-4px;margin-right:8px'>");
        if (sky == 0) {
            b.append("<circle cx=12 cy=12 r=\"4.4\"/>");
            for (int i = 0; i < 8; i++) {
                double turn = Math.PI * i / 4.0;
                double x1 = 12 + Math.cos(turn) * 7.2;
                double y1 = 12 + Math.sin(turn) * 7.2;
                double x2 = 12 + Math.cos(turn) * 9.6;
                double y2 = 12 + Math.sin(turn) * 9.6;
                b.append("<path d='M").append(round(x1)).append(" ").append(round(y1))
                    .append("L").append(round(x2)).append(" ").append(round(y2)).append("'/>");
            }
        } else {
            b.append("<path d='M7.5 16.5h9a3.6 3.6 0 0 0 .2-7.2 5.2 5.2 0 0 0-9.9 1.3 ")
                .append("3 3 0 0 0 .7 5.9z'/>");
            if (sky == 2) {
                b.append("<path d='M5 20h9'/><path d='M8 22.4h8'/>");
            } else if (sky == 3) {
                b.append("<path d='M9 19.4l-1 2.6'/><path d='M13 19.4l-1 2.6'/>")
                    .append("<path d='M17 19.4l-1 2.6'/>");
            } else if (sky == 4) {
                b.append("<path d='M9 20.6h.01'/><path d='M13 22.4h.01'/>")
                    .append("<path d='M16.6 20.6h.01'/>");
            } else if (sky == 5) {
                b.append("<path d='M13.4 18.6l-3.4 2.8h3.4L10 24'/>");
            }
        }
        return b.append("</svg>").toString();
    }

    private static String round(double value) {
        return String.valueOf(Math.round(value * 10.0) / 10.0);
    }

    /**
     * The widget's own skin: its ground is the ground of this application, and
     * the only thing to set is how much of the wallpaper shows through it.
     */
    public static String skin(int solid) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("widget")));
        b.append("<div class=wall><div class=sample style='opacity:")
            .append(solid / 100.0).append("'><span class=stime>21:00</span>")
            .append("<span class=sorb></span></div></div>");
        b.append("<label>").append(safe(Words.s("widget"))).append("</label>");
        b.append("<input id=a type=range min=15 max=100 value='").append(solid).append("'>");
        b.append("<div><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("location.href='nixie:board?a='+a.value\">")
            .append(safe(Words.s("save"))).append("</a></div>");
        b.append("<script>a.oninput=function(){")
            .append("document.querySelector('.sample').style.opacity=a.value/100;")
            .append("a.style.background='linear-gradient(90deg,")
            .append(Tone.hex(Tone.container())).append(",")
            .append(Tone.hex(Tone.primary())).append(")'};a.oninput();</script>");
        b.append("</body></html>");
        return b.toString();
    }

    /**
     * Our own weather, not somebody's search results. The browser already
     * asked the question; sending you to an engine to ask it again gives a
     * card at one of them and a page of links at another.
     *
     * The page reads from now outward: one card for this moment, then the
     * hours, then the days. A number stands where its time is, so a chance
     * of rain for the whole day sits on the day, not beside the wind.
     */
    public static String weather() {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("weather"), sections()));

        if (Sky.degrees() == Sky.MISSING) {
            b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
                .append(safe(Words.s("none"))).append("</p></body></html>");
            return b.toString();
        }

        int rank = 0;
        b.append(now(rank++));

        if (Sky.hours() > 0) {
            b.append(rise(rank++)).append("<div class=strip>");
            for (int i = 0; i < Sky.hours(); i++) {
                b.append("<span class=hourly><span class=at>")
                    .append(safe(Sky.hourWhen(i))).append("</span>")
                    .append("<span class=hmark>").append(mark(Sky.hourSky(i)))
                    .append("</span><span class=hwarm>").append(Sky.hourWarm(i))
                    .append("&#176;</span><span class=hwet>")
                    .append(Sky.hourRain(i)).append("%</span></span>");
            }
            b.append("</div></div>");
        }

        b.append(rise(rank++));
        for (int i = 0; i < Sky.days(); i++) {
            int wet = Sky.rain(i);
            b.append("<div class=day2><span class=mark>").append(mark(Sky.sky(i)))
                .append("</span><span class=when>")
                .append(i == 0 ? safe(Words.s("today")) : safe(Sky.weekday(i)))
                .append("</span><span class=dwet>")
                .append(wet == Sky.MISSING ? "" : (wet + "%"))
                .append("</span><span class=hot>").append(Sky.high(i))
                .append("&#176;</span><span class=cold>").append(Sky.low(i))
                .append("&#176;</span></div>");
        }
        b.append("</div>");

        b.append("<p class=source>").append(safe(Words.s("sky_sources"))).append("</p>");
        b.append("</body></html>");
        return b.toString();
    }

    /** Each section arrives a beat after the one above it. */
    private static String rise(int rank) {
        return "<div class=part style='animation-delay:" + (rank * 60) + "ms'>";
    }

    /**
     * Everything that is true at this moment, on one card: the sky and the
     * warmth large, the next two hours under them, and the rest as capsules.
     * A capsule takes the accent only when its number asks something of you,
     * so colour on this card is news, and a quiet day is a quiet card.
     */
    private static String now(int rank) {
        StringBuilder b = new StringBuilder();
        b.append(rise(rank)).append("<div class=hero style='background:")
            .append("linear-gradient(155deg,").append(Tone.hex(Tone.lit(0.22f, 0.9f)))
            .append(" 0%,").append(Tone.hex(Tone.container())).append(" 58%)'>");

        b.append("<div class=top><span class=sky>").append(mark(Sky.sky()))
            .append("</span><span class=temp>").append(Sky.degrees())
            .append("&#176;</span><span class=where>")
            .append("<a class=place href='nixie:place'>").append(safe(Sky.place()))
            .append("</a>");
        if (Sky.feels() != Sky.MISSING) {
            b.append("<span class=feel>").append(safe(Words.s("feels"))).append(" ")
                .append(Sky.feels()).append("&#176;</span>");
        }
        b.append("</span></div>");

        b.append(soon(rank));
        b.append(capsules(rank));
        b.append(grains(rank));
        return b.append("</div></div>").toString();
    }

    /**
     * The next two hours in quarters. A column for each, its height the water
     * falling in that quarter, and a plain sentence over them when it starts.
     * Two dry hours are one sentence and the span it covers: eight empty
     * columns in a row only look like something still loading.
     */
    private static String soon(int rank) {
        int steps = Sky.steps();
        if (steps <= 0) {
            return "";
        }
        float most = 0f;
        int first = -1;
        boolean snow = false;
        for (int i = 0; i < steps; i++) {
            float water = Sky.wetAt(i) + Sky.snowAt(i);
            if (water > most) {
                most = water;
            }
            if (first < 0 && water > 0.02f) {
                first = i;
                snow = Sky.snowAt(i) > Sky.wetAt(i);
            }
        }
        StringBuilder b = new StringBuilder();
        if (first < 0) {
            return b.append("<div class=soon><span class=says>")
                .append(safe(Words.s("dry"))).append("</span><span class=span>")
                .append(safe(Sky.quarterFrom())).append(" \u2013 ")
                .append(safe(Sky.quarterTo())).append("</span></div>").toString();
        }
        b.append("<div class='soon wet'><span class=says>");
        if (first == 0) {
            b.append(safe(snow ? Words.s("snowing") : Words.s("raining")));
        } else {
            b.append(safe(snow ? Words.s("snow_in") : Words.s("rain_in")))
                .append(" ").append(first * 15).append(" ").append(safe(Words.s("min")));
        }
        b.append("</span><span class=bars>");
        for (int i = 0; i < steps; i++) {
            float water = Sky.wetAt(i) + Sky.snowAt(i);
            int tall = most <= 0f ? 4 : Math.max(4, Math.round(water / most * 40f));
            b.append("<span class=bar style='height:").append(tall)
                .append("px;animation-delay:").append(rank * 60 + i * 40).append("ms;")
                .append("background:").append(water > 0.02f
                    ? Tone.hex(Tone.primary()) : Tone.hex(Tone.containerHigh()))
                .append("'></span>");
        }
        b.append("</span><span class=ticks><span>").append(safe(Sky.quarterFrom()))
            .append("</span><span>").append(safe(Sky.quarterTo())).append("</span></span>");
        return b.append("</div>").toString();
    }

    /** The small facts of the moment, each a capsule, in the order they are looked for. */
    private static String capsules(int rank) {
        StringBuilder b = new StringBuilder("<div class=caps>");
        int[] beat = {rank * 60 + 120};

        if (Sky.wind() != Sky.MISSING) {
            b.append(capsule(blow(Sky.whence()) + Sky.wind(), Words.s("wind"),
                Sky.wind() >= 11, beat));
        }
        if (Sky.wet() != Sky.MISSING) {
            b.append(capsule(Sky.wet() + "%", Words.s("wet"), false, beat));
        }
        if (Sky.press() != Sky.MISSING) {
            b.append(capsule(Sky.inMercury() + " \u00B7 " + Sky.press(), Words.s("press"),
                false, beat));
        }
        int burn = Sky.burn();
        if (burn != Sky.MISSING) {
            b.append(capsule(String.valueOf(burn), burn >= 3
                ? Words.s("sun") + " \u00B7 " + burnt(burn) : Words.s("sun"), burn >= 3, beat));
        }
        if (Sky.sniffed()) {
            if (Sky.air() != Sky.MISSING) {
                b.append(capsule(String.valueOf(Sky.air()), Words.s("air"),
                    Sky.air() >= 60, beat));
            }
            if (Sky.dust() != Sky.MISSING) {
                b.append(capsule(String.valueOf(Sky.dust()), "pm2.5", Sky.dust() >= 25, beat));
            }
            int worst = worstPollen();
            if (Sky.pollen(worst) > 0) {
                b.append(capsule(String.valueOf(Sky.pollen(worst)), pollenName(worst),
                    Sky.pollen(worst) >= 10, beat));
            } else {
                b.append(capsule("", Words.s("no_pollen"), false, beat));
            }
        }
        /* The two long capsules close the list, so the short ones pack
           together above them instead of leaving holes at line ends. */
        if (Sky.dawn().length() > 0) {
            b.append(capsule(Sky.dawn() + " \u2013 " + Sky.dusk(), Words.s("light"),
                false, beat));
        }
        float kp = Sky.storm();
        if (kp >= 0f) {
            int rounded = Math.round(kp);
            String verdict = rounded >= 5 ? Words.s("aurora")
                : (rounded >= 4 ? Words.s("maybe") : Words.s("quiet"));
            b.append(capsule(String.valueOf(rounded),
                Words.s("geomagnetic") + " \u00B7 " + verdict, rounded >= 4, beat));
        }
        return b.append("</div>").toString();
    }

    /** One capsule; the beat moves on so each arrives a little after the last. */
    private static String capsule(String value, String name, boolean asks, int[] beat) {
        String out = "<span class='cap" + (asks ? " asks" : "")
            + "' style='animation-delay:" + beat[0] + "ms'>"
            + (value.length() > 0 ? "<span class=cv>" + value + "</span>" : "")
            + "<span class=cl>" + safe(name) + "</span></span>";
        beat[0] += 40;
        return out;
    }

    private static int worstPollen() {
        int worst = 0;
        for (int i = 1; i < 4; i++) {
            if (Sky.pollen(i) > Sky.pollen(worst)) {
                worst = i;
            }
        }
        return worst;
    }

    private static String pollenName(int kind) {
        String[] names = {"alder", "birch", "grass", "mugwort"};
        return Words.s(names[kind]);
    }

    /**
     * What is flying, kind by kind. Nine months a year every count is zero,
     * and four empty bars say nothing worth the room: the bars appear when
     * something is in the air, and a single capsule says so when nothing is.
     */
    private static String grains(int rank) {
        if (!Sky.sniffed()) {
            return "";
        }
        int flying = 0;
        for (int i = 0; i < 4; i++) {
            if (Sky.pollen(i) > 0) {
                flying++;
            }
        }
        if (flying == 0) {
            return "";
        }
        StringBuilder b = new StringBuilder("<div class=grains>");
        for (int i = 0; i < 4; i++) {
            int count = Sky.pollen(i);
            int width = count <= 0 ? 3 : Math.min(100, Math.round(count / 50f * 100f));
            b.append("<span class=grain><span class=gname>").append(safe(pollenName(i)))
                .append("</span><span class=gbar><span class=gfill style='width:")
                .append(width).append("%;animation-delay:")
                .append(rank * 60 + 300 + i * 50).append("ms;background:")
                .append(count >= 10 ? Tone.hex(Tone.primary())
                    : Tone.hex(Tone.faint()))
                .append("'></span></span><span class=gnum>")
                .append(count < 0 ? "\u2014" : String.valueOf(count))
                .append("</span></span>");
        }
        return b.append("</div>").toString();
    }

    /** Motion and shape for the sky page: arrivals, columns, capsules, grains. */
    private static String sections() {
        String on = Tone.hex(Tone.onSurface());
        String faint = Tone.hex(Tone.faint());
        StringBuilder b = new StringBuilder();
        b.append(".part{opacity:0;transform:translateY(14px);")
            .append("animation:part 460ms cubic-bezier(.2,0,0,1) forwards}")
            .append("@keyframes part{to{opacity:1;transform:translateY(0)}}")

            /* The card of the moment: the largest thing on the page, so the
               largest radius the form allows. */
            .append(".hero{border-radius:34px;padding:22px 20px 20px;margin:4px 0 14px}")
            .append(".top{display:flex;align-items:center;gap:12px}")
            .append(".sky{display:flex}.sky svg{width:52px;height:52px}")
            .append(".temp{font-size:68px;line-height:1;letter-spacing:-2px;color:")
            .append(on).append("}")
            .append(".where{flex:1;min-width:0;display:flex;flex-direction:column;")
            .append("align-items:flex-end;text-align:right;gap:2px}")
            .append("a.place{max-width:100%;overflow:hidden;text-overflow:ellipsis;")
            .append("white-space:nowrap;text-decoration:none;font-size:16px;color:")
            .append(on).append("}")
            .append(".feel{font-size:13px;color:").append(faint).append("}")

            .append(".soon{margin-top:18px}")
            .append(".soon:not(.wet){display:flex;align-items:baseline;")
            .append("justify-content:space-between;gap:12px}")
            .append(".says{font-size:17px;color:").append(on).append("}")
            .append(".soon.wet .says{display:block;margin-bottom:10px}")
            .append(".span{font-size:12px;color:").append(faint).append("}")
            .append(".bars{display:flex;align-items:flex-end;gap:6px;height:44px}")
            .append(".bar{flex:1;border-radius:4px;transform-origin:bottom;")
            .append("transform:scaleY(0);animation:grow 420ms cubic-bezier(.2,0,0,1) forwards}")
            .append("@keyframes grow{to{transform:scaleY(1)}}")
            .append(".ticks{display:flex;justify-content:space-between;margin-top:8px;")
            .append("font-size:11px;color:").append(faint).append("}")

            /* Capsules: full round ends, the tone above the card, and the
               accent only for a number that asks something of you. */
            .append(".caps{display:flex;flex-wrap:wrap;gap:8px;margin-top:18px}")
            .append(".cap{display:inline-flex;align-items:baseline;gap:7px;")
            .append("padding:8px 15px;border-radius:999px;background:")
            .append(Tone.hex(Tone.containerHigh())).append(";opacity:0;")
            .append("animation:part 460ms cubic-bezier(.2,0,0,1) forwards}")
            .append(".cv{font-size:16px;color:").append(on).append("}")
            .append(".cl{font-size:12px;color:").append(Tone.hex(Tone.onVariant())).append("}")
            .append(".cap.asks{background:").append(Tone.hex(Tone.primary())).append("}")
            .append(".cap.asks .cv,.cap.asks .cl{color:")
            .append(Tone.hex(Tone.onAccent())).append("}")
            .append(".cap.asks svg{stroke:").append(Tone.hex(Tone.onAccent())).append("}")

            .append(".grains{margin-top:16px}")
            .append(".grain{display:flex;align-items:center;gap:12px;margin:8px 0}")
            .append(".gname{width:74px;font-size:13px;color:")
            .append(Tone.hex(Tone.onVariant())).append("}")
            .append(".gbar{flex:1;height:8px;border-radius:4px;overflow:hidden;background:")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append(".gfill{display:block;height:100%;border-radius:4px;")
            .append("transform-origin:left;transform:scaleX(0);")
            .append("animation:wide 480ms cubic-bezier(.2,0,0,1) forwards}")
            .append("@keyframes wide{to{transform:scaleX(1)}}")
            .append(".gnum{width:38px;text-align:right;font-size:12px;color:")
            .append(faint).append("}")

            .append(".strip{display:flex;gap:8px;overflow-x:auto;padding-bottom:6px;")
            .append("margin-bottom:12px}")
            .append(".hourly{flex:none;width:62px;display:flex;flex-direction:column;")
            .append("align-items:center;gap:5px;padding:12px 0;border-radius:22px;")
            .append("background:").append(Tone.hex(Tone.container())).append("}")
            .append(".at{font-size:12px;color:").append(faint).append("}")
            .append(".hmark svg{width:22px;height:22px}")
            .append(".hwarm{font-size:16px;color:").append(on).append("}")
            .append(".hwet{font-size:11px;color:").append(Tone.hex(Tone.primary())).append("}")
            .append(".dwet{font-size:12px;width:44px;text-align:right;color:")
            .append(Tone.hex(Tone.primary())).append("}")

            .append(".source{font-size:11px;line-height:1.5;margin:22px 0 0;text-align:center;")
            .append("color:").append(faint).append("}");
        return b.toString();
    }

    /** The room the colour page lives in, lent to any page that wants it. */
    private static String glow() {
        StringBuilder b = new StringBuilder();
        b.append("#glow{position:fixed;left:0;right:0;top:0;bottom:0;overflow:hidden;")
            .append("pointer-events:none;z-index:0;filter:blur(86px);opacity:.9}")
            .append(".blob{position:absolute;border-radius:50%;will-change:transform}")
            .append("#b1{width:96vw;height:52vh;left:-18vw;top:-18vh;")
            .append("animation:d1 38s ease-in-out infinite alternate}")
            .append("#b2{width:80vw;height:44vh;left:28vw;top:-6vh;")
            .append("animation:d2 47s ease-in-out infinite alternate}")
            .append("#b3{width:104vw;height:46vh;left:-24vw;top:14vh;")
            .append("animation:d3 61s ease-in-out infinite alternate}")
            .append("@keyframes d1{from{transform:translate3d(0,0,0) scale(1)}")
            .append("to{transform:translate3d(15vw,8vh,0) scale(1.2)}}")
            .append("@keyframes d2{from{transform:translate3d(0,0,0) scale(1.06)}")
            .append("to{transform:translate3d(-19vw,11vh,0) scale(.88)}}")
            .append("@keyframes d3{from{transform:translate3d(0,0,0) scale(.94)}")
            .append("to{transform:translate3d(11vw,-9vh,0) scale(1.24)}}")
            .append("#veil{position:fixed;left:0;right:0;top:0;bottom:0;pointer-events:none;")
            .append("z-index:1;background:linear-gradient(180deg,")
            .append(Tone.rgba(Tone.surface(), .05f)).append(" 0%,")
            .append(Tone.rgba(Tone.surface(), .34f)).append(" 42%,")
            .append(Tone.rgba(Tone.surface(), .78f)).append(" 72%,")
            .append(Tone.hex(Tone.surface())).append(" 92%)}")
            .append("body>*:not(#glow):not(#veil){position:relative;z-index:2}");
        return b.toString();
    }

    /**
     * An arrow turned to where the wind comes from. A compass letter would
     * need translating and a number would need reading; an arrow needs
     * neither, and the speed stands beside it.
     */
    private static String blow(int whence) {
        if (whence == Sky.MISSING) {
            return "";
        }
        return "<svg width=16 height=16 viewBox='0 0 24 24' fill=none stroke='"
            + Tone.hex(Tone.primary()) + "' stroke-width=2 stroke-linecap=round "
            + "style='vertical-align:-2px;margin-right:5px;transform:rotate("
            + ((whence + 180) % 360) + "deg)'>"
            + "<path d='M12 4v16'/><path d='M7 9L12 4l5 5'/></svg>";
    }

    /** What the number of the sun means for a body standing under it. */
    private static String burnt(int burn) {
        if (burn <= 2) {
            return Words.s("uv_low");
        }
        return burn <= 5 ? Words.s("uv_mid") : Words.s("uv_high");
    }

    /**
     * Where to ask about the sky. A name typed by hand, never a position taken
     * from the phone: a browser that refuses geolocation to pages keeps the
     * same rule for itself.
     */
    public static String places(String now, String[][] found, String asked) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("place")));
        b.append("<label>").append(safe(Words.s("place"))).append("</label>");
        b.append("<input id=q value='").append(safe(asked)).append("' placeholder='")
            .append(safe(now)).append("'>");
        b.append("<div><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("location.href='nixie:find?q='+encodeURIComponent(q.value)\">")
            .append(safe(Words.s("find"))).append("</a>")
            .append("<a class=pill href='nixie:standing'>")
            .append(safe(Words.s("standing"))).append("</a></div>");
        if (found != null) {
            for (int i = 0; i < found.length; i++) {
                b.append("<a class='card").append(found[i][0].equals(now) ? " here" : "")
                    .append("' href='nixie:here?i=").append(i)
                    .append("'><span class=plate>").append(sign("weather", false))
                    .append("</span><span class=two><span class=name>")
                    .append(safe(found[i][0])).append("</span><span class=host>")
                    .append(safe(found[i][3])).append("</span></span></a>");
            }
        }
        b.append("</body></html>");
        return b.toString();
    }

    /**
     * A page that did not arrive, drawn by us. The engine has its own, in its
     * own colours and its own words, and it looks like a hole in the middle
     * of the application.
     */
    public static String oops(String title, String host, String why) {
        StringBuilder b = new StringBuilder();
        /* The page stands on the address that failed, so the engine would go
           back there for the site's little icon, fail again, and report it
           again. An empty icon of its own keeps it from asking. */
        b.append("<!doctype html><html><head><meta charset=utf-8>")
            .append("<meta name=format-detection content='telephone=no,date=no,address=no'>")
            .append("<meta name=viewport ")
            .append("content='width=device-width,initial-scale=1'>")
            .append("<link rel=icon href='data:,'><style>")
            .append("*{box-sizing:border-box}")
            .append("body{margin:0;padding:26px 22px;background:")
            .append(Tone.hex(Tone.surface())).append(";color:")
            .append(Tone.hex(Tone.onSurface())).append(";font:16px/1.5 sans-serif;")
            .append("display:flex;flex-direction:column;align-items:flex-start;")
            .append("justify-content:center;min-height:82vh}")
            .append("h1{font-size:26px;font-weight:400;margin:18px 0 6px}")
            .append("p{margin:0 0 4px;font-size:14px;color:")
            .append(Tone.hex(Tone.onVariant())).append("}")
            .append("p.why{color:").append(Tone.hex(Tone.faint())).append("}")
            .append("a.pill{display:inline-block;background:")
            .append(Tone.hex(Tone.containerHigh())).append(";color:")
            .append(Tone.hex(Tone.onSurface()))
            .append(";border-radius:24px;padding:13px 22px;margin:18px 8px 0 0;")
            .append("text-decoration:none;font-size:16px}")
            .append("a.go{background:").append(Tone.hex(Tone.primary())).append(";color:")
            .append(Tone.hex(Tone.onAccent())).append("}")
            .append("</style></head><body>");
        b.append("<svg width=44 height=44 viewBox='0 0 24 24' fill=none stroke='")
            .append(Tone.hex(Tone.primary()))
            .append("' stroke-width=2 stroke-linecap=round>")
            .append("<path d='M3 12h6'/><path d='M15 12h6'/>")
            .append("<path d='M9 8v8'/><path d='M15 8v8'/></svg>");
        b.append("<h1>").append(safe(title)).append("</h1>");
        b.append("<p>").append(safe(host)).append("</p>");
        b.append("<p class=why>").append(safe(why)).append("</p>");
        b.append("<div><a class='pill go' href='nixie:retry'>")
            .append(safe(Words.s("retry"))).append("</a>")
            .append("<a class=pill href='nixie:home'>").append(safe(Words.s("home")))
            .append("</a></div>");
        return b.append("</body></html>").toString();
    }

    /** A page that is still being fetched. */
    public static String waiting(String title) {
        return head(title) + "<p style='color:" + Tone.hex(Tone.faint()) + "'>"
            + safe(Words.s("wait")) + "</p></body></html>";
    }

    /** What the server actually sent, before any script rearranged it. */
    public static String source(String host, String text) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("source")));
        b.append("<p class=quietline>").append(safe(host)).append(" &middot; ")
            .append(text.length()).append("</p>");
        b.append("<pre class=log>").append(safe(text)).append("</pre>");
        return b.append("</body></html>").toString();
    }

    /**
     * What this place keeps on the phone and what it asked of it. The first
     * half can be wiped, for this site alone, and only by pressing twice: a
     * sign-in lives there too. The shared page cache is named, not touched,
     * because it cannot be cut by site.
     *
     * A count below zero means it could not be read.
     */
    public static String site(String host, java.util.ArrayList<String> lines,
                              int cookies, long bytes, int entries) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("site"), ".said{min-width:0;overflow-wrap:anywhere}"
            + ".stamp{flex:none;font-size:13px;white-space:nowrap;color:"
            + Tone.hex(Tone.faint()) + "}"));
        b.append("<p class=quietline>").append(safe(host)).append("</p>");
        if (host.length() == 0) {
            b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
                .append(safe(Words.s("none"))).append("</p></body></html>");
            return b.toString();
        }

        b.append("<h2>").append(safe(Words.s("stored"))).append("</h2>");
        b.append(kept(sign("cookies", ink(cookies > 0)), Words.s("cookies"),
            cookies < 0 ? "\u2014" : String.valueOf(cookies)));
        String held;
        if (bytes < 0 && entries < 0) {
            held = "\u2014";
        } else {
            StringBuilder h = new StringBuilder();
            h.append(size(Math.max(0L, bytes)));
            if (entries > 0) {
                h.append(" \u00B7 ").append(Words.s("entries_n")).append(" ").append(entries);
            }
            held = h.toString();
        }
        b.append(kept(sign("storage", ink(bytes > 0 || entries > 0)), Words.s("storage"),
            held));
        b.append("<p class=quietline>").append(safe(Words.s("cache_shared"))).append("</p>");

        /* Pressed once, the capsule fills and asks; pressed again within a
           few seconds, it forgets. Left alone, it goes back to asking
           nothing. No window of its own. */
        String ask = safe(quoted(Words.s("forget_sure")));
        String calm = safe(quoted(Words.s("forget_site")));
        b.append("<div><a class=pill id=forget href='javascript:void(0)' onclick=\"")
            .append("var f=document.getElementById('forget');")
            .append("if(f.dataset.armed){location.href='nixie:forgetdata?h=")
            .append(android.net.Uri.encode(host)).append("';return}")
            .append("f.dataset.armed='1';f.className='pill go';f.textContent='")
            .append(ask).append("';")
            .append("setTimeout(function(){delete f.dataset.armed;f.className='pill';")
            .append("f.textContent='").append(calm).append("'},4000)\">")
            .append(safe(Words.s("forget_site"))).append("</a></div>");

        b.append("<h2>").append(safe(Words.s("asked"))).append("</h2>");
        if (lines.isEmpty()) {
            b.append("<p class=quietline>").append(safe(Words.s("none"))).append("</p>");
            return b.append("</body></html>").toString();
        }
        for (int i = 0; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\t");
            String when = parts.length > 0 ? parts[0] : "";
            String what = parts.length > 1 ? parts[1] : "";
            boolean given = parts.length > 2 && "yes".equals(parts[2]);
            b.append("<div class=day2><span class=mark>")
                .append(given ? sign("marks", ink(true)) : sign("log", ink(false)))
                .append("</span><span class='when said'>").append(safe(asked(what)))
                .append("</span><span class=stamp>").append(safe(stamp(when)))
                .append("</span></div>");
        }
        b.append("<div><a class=pill href='nixie:forgetsite?h=")
            .append(android.net.Uri.encode(host)).append("'>")
            .append(safe(Words.s("clear"))).append("</a></div>");
        return b.append("</body></html>").toString();
    }

    /**
     * What was asked, in the reader's words. The record keeps English, and
     * the engine's own names for the camera and the microphone.
     */
    private static String asked(String what) {
        if (what.startsWith("[") && what.endsWith("]")) {
            String[] parts = what.substring(1, what.length() - 1).split(",");
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                String one = parts[i].trim();
                String word;
                if (one.endsWith("VIDEO_CAPTURE")) {
                    word = Words.s("camera");
                } else if (one.endsWith("AUDIO_CAPTURE")) {
                    word = Words.s("microphone");
                } else if (one.endsWith("PROTECTED_MEDIA_ID")) {
                    word = Words.s("guarded");
                } else {
                    int dot = one.lastIndexOf('.');
                    word = dot < 0 ? one : one.substring(dot + 1);
                }
                out.append(i > 0 ? ", " : "").append(word);
            }
            return out.toString();
        }
        if (what.equals(Words.en("no_file"))) {
            return Words.s("files");
        }
        return Words.again(what);
    }

    /** The record's moment in figures, which need no translating. */
    private static String stamp(String when) {
        try {
            java.text.SimpleDateFormat kept =
                new java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.US);
            java.util.Date at = kept.parse(when);
            return new java.text.SimpleDateFormat("d.MM HH:mm", java.util.Locale.ROOT).format(at);
        } catch (Exception broken) {
            return when;
        }
    }

    /**
     * A capsule that asks before it acts: the first press fills it and
     * changes its word, a second press within a few seconds goes, and left
     * alone it quietly goes back to asking nothing.
     */
    private static String twice(String id, String href, String calm, String sure, boolean filled) {
        String rest = filled ? "pill go" : "pill";
        return "<a class='" + rest + "' id=" + id + " href='javascript:void(0)' onclick=\""
            + "var f=document.getElementById('" + id + "');"
            + "if(f.dataset.armed){location.href='" + href + "';return}"
            + "f.dataset.armed='1';f.className='pill go';f.textContent='"
            + safe(quoted(sure)) + "';"
            + "setTimeout(function(){delete f.dataset.armed;f.className='" + rest + "';"
            + "f.textContent='" + safe(quoted(calm)) + "'},4000)\">"
            + safe(calm) + "</a>";
    }

    /**
     * What the browser has fetched, by kind, the kind that changed last on
     * top. A file still coming shows how far it has got and can be stopped;
     * a failed one can be tried again; a finished one opens, goes to someone,
     * or goes away after a second press.
     */
    public static String grabs(java.util.ArrayList<Pile.Got> all) {
        StringBuilder b = new StringBuilder();
        String bar = Tone.hex(Tone.containerHigh());
        b.append(head(Words.s("downloads"), reels()
            + ".bar{height:4px;border-radius:2px;margin-top:12px;background:" + bar + "}"
            + ".bar span{display:block;height:100%;border-radius:2px;background:"
            + Tone.hex(Tone.primary()) + "}"));
        if (all.isEmpty()) {
            b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
                .append(safe(Words.s("no_downloads"))).append("</p></body></html>");
            return b.toString();
        }
        java.util.ArrayList<String> order = new java.util.ArrayList<String>();
        for (int i = 0; i < all.size(); i++) {
            if (!order.contains(all.get(i).shelf)) {
                order.add(all.get(i).shelf);
            }
        }
        int rank = 0;
        for (int k = 0; k < order.size(); k++) {
            String shelf = order.get(k);
            b.append("<h2>").append(safe(shelfWord(shelf))).append("</h2>");
            for (int i = 0; i < all.size(); i++) {
                Pile.Got g = all.get(i);
                if (!shelf.equals(g.shelf)) {
                    continue;
                }
                b.append(got(g, rank++));
            }
        }
        return b.append("</body></html>").toString();
    }

    private static String shelfWord(String shelf) {
        if (android.os.Environment.DIRECTORY_PICTURES.equals(shelf)) {
            return Words.s("pictures");
        }
        if (android.os.Environment.DIRECTORY_MOVIES.equals(shelf)) {
            return Words.s("video");
        }
        if (android.os.Environment.DIRECTORY_MUSIC.equals(shelf)) {
            return Words.s("music");
        }
        if (android.os.Environment.DIRECTORY_DOCUMENTS.equals(shelf)) {
            return Words.s("documents");
        }
        return Words.s("other_files");
    }

    private static String shelfSign(String shelf) {
        if (android.os.Environment.DIRECTORY_PICTURES.equals(shelf)) {
            return "picture";
        }
        if (android.os.Environment.DIRECTORY_MOVIES.equals(shelf)) {
            return "video";
        }
        if (android.os.Environment.DIRECTORY_MUSIC.equals(shelf)) {
            return "audio";
        }
        if (android.os.Environment.DIRECTORY_DOCUMENTS.equals(shelf)) {
            return "inside";
        }
        return "box";
    }

    private static String got(Pile.Got g, int rank) {
        StringBuilder b = new StringBuilder();
        String key = android.net.Uri.encode(g.key);
        String id = "g" + rank;
        StringBuilder line = new StringBuilder();
        if (g.state == Pile.RUNNING && g.size > 0) {
            line.append(size(g.done)).append(" / ").append(size(g.size));
        } else if (g.size > 0) {
            line.append(size(g.size));
        }
        if (g.when > 0) {
            if (line.length() > 0) {
                line.append(" \u00B7 ");
            }
            line.append(new java.text.SimpleDateFormat("d.MM HH:mm", java.util.Locale.ROOT)
                .format(new java.util.Date(g.when)));
        }
        String where = g.from.length() > 0 ? host(g.from) : "";
        if (where.length() > 0) {
            line.append(" \u00B7 ").append(where);
        }
        b.append(rise(rank)).append("<div class=reel>")
            .append("<div class=rtop><span class=plate>")
            .append(sign(shelfSign(g.shelf), g.state != Pile.READY))
            .append("</span><span class=two><span class=name>")
            .append(safe(g.name.length() > 0 ? g.name : Words.s("untitled")))
            .append("</span><span class=host>").append(safe(line.toString()))
            .append("</span></span></div>");

        if (g.state == Pile.RUNNING || g.state == Pile.WAITING) {
            int part = g.size > 0 ? (int) Math.min(100L, g.done * 100L / g.size) : 0;
            b.append("<div class=tags><span class='tag hot'>")
                .append(safe(Words.s(g.state == Pile.RUNNING ? "running" : "queued")))
                .append(g.state == Pile.RUNNING && g.size > 0 ? " \u00B7 " + part + "%" : "")
                .append("</span></div>");
            b.append("<div class=bar><span style='width:").append(part).append("%'></span></div>");
            b.append("<div class=acts>")
                .append(twice(id, "nixie:grab?do=drop&k=" + key, Words.s("cancel"),
                    Words.s("delete_sure"), false))
                .append("</div>");
        } else if (g.state == Pile.FAILED) {
            b.append("<div class=tags><span class=tag>").append(safe(Words.s("failed")))
                .append("</span></div><div class=acts>");
            if (g.from.startsWith("http")) {
                b.append("<a class='pill go' href='nixie:grab?do=again&k=").append(key)
                    .append("'>").append(safe(Words.s("retry"))).append("</a>");
            }
            b.append(twice(id, "nixie:grab?do=drop&k=" + key, Words.s("delete"),
                Words.s("delete_sure"), false)).append("</div>");
        } else {
            b.append("<div class=acts>")
                .append("<a class='pill go' href='nixie:grab?do=open&k=").append(key).append("'>")
                .append(safe(Words.s("open"))).append("</a>")
                .append("<a class=pill href='nixie:grab?do=send&k=").append(key).append("'>")
                .append(safe(Words.s("share"))).append("</a>")
                .append(twice(id, "nixie:grab?do=drop&k=" + key, Words.s("delete"),
                    Words.s("delete_sure"), false))
                .append("</div>");
        }
        return b.append("</div></div>").toString();
    }

    /**
     * A document, page under page. Each page keeps its own shape before it
     * is drawn, so the column does not jump as pictures arrive; each is
     * asked for only when it comes near the screen, at the width it will be
     * shown. The pictures are asked for at a secure address under a name the
     * network reserves for things that do not exist, so the engine treats
     * them as ordinary pictures and nothing could ever answer but the
     * browser. A quiet capsule in the corner says where you are.
     */
    public static String leaf(String name, String token, int[] wide, int[] tall, String key) {
        String faint = Tone.hex(Tone.faint());
        StringBuilder b = new StringBuilder();
        b.append(head(name, "body{padding:16px 8px 90px}"
            + "h1{font-size:18px;line-height:1.3;margin:6px 8px 14px;overflow-wrap:anywhere}"
            + ".acts{margin:0 8px 14px}"
            + ".pg{margin:0 0 6px;border-radius:6px;overflow:hidden;background:#fff}"
            + ".pg img{display:block;width:100%;height:100%}"
            + ".pn{margin:0 0 16px;text-align:center;font-size:11px;color:" + faint + "}"
            /* The page lifts every direct child above its glow; the counter
               must stay pinned regardless. */
            + "#where{position:fixed!important;top:12px;right:12px;z-index:5;padding:6px 12px;"
            + "border-radius:999px;font-size:12px;background:"
            + Tone.hex(Tone.solid(Tone.containerHigh())) + ";color:"
            + Tone.hex(Tone.onVariant()) + "}"));
        if (key != null) {
            b.append("<div class=acts><a class=pill href='nixie:grab?do=hand&k=")
                .append(android.net.Uri.encode(key)).append("'>")
                .append(safe(Words.s("open_app"))).append("</a></div>");
        }
        int count = wide.length;
        b.append("<span class=where id=where>1 / ").append(count).append("</span>");
        for (int i = 0; i < count; i++) {
            b.append("<div class=pg style='aspect-ratio:").append(wide[i]).append('/')
                .append(tall[i]).append("'><img loading=lazy decoding=async alt='' data-n=")
                .append(i).append("></div><p class=pn>").append(i + 1).append(" / ")
                .append(count).append("</p>");
        }
        b.append("<script>(function(){")
            .append("var w=Math.min(2048,Math.round(window.innerWidth*Math.min(2,")
            .append("window.devicePixelRatio||1)));")
            .append("var all=document.querySelectorAll('img[data-n]');")
            .append("for(var i=0;i<all.length;i++){all[i].src='https://nixie.invalid/leaf/")
            .append(token).append("/'+all[i].getAttribute('data-n')+'?w='+w}")
            .append("var where=document.getElementById('where'),pages=")
            .append("document.querySelectorAll('.pg'),last=-1;")
            .append("function mark(){var mid=window.innerHeight/2,at=0;")
            .append("for(var i=0;i<pages.length;i++){var r=pages[i].getBoundingClientRect();")
            .append("if(r.top<=mid){at=i}else{break}}")
            .append("if(at!==last){last=at;where.textContent=(at+1)+' / '+pages.length}}")
            .append("window.addEventListener('scroll',mark,{passive:true});mark()")
            .append("})()</script></body></html>");
        return b.toString();
    }

    /**
     * A text document laid out for reading: the browser's own words and
     * accent, a comfortable measure, and the words free to be picked and
     * copied, unlike the rest of our screens.
     */
    public static String scroll(String name, String body, String key) {
        String on = Tone.hex(Tone.onSurface());
        String soft = Tone.hex(Tone.onVariant());
        String faint = Tone.hex(Tone.faint());
        String high = Tone.hex(Tone.containerHigh());
        String lit = Tone.hex(Tone.primary());
        StringBuilder b = new StringBuilder();
        b.append(head(name, "h1{font-size:18px;line-height:1.3;overflow-wrap:anywhere}"
            + ".doc,.doc *{-webkit-user-select:text;user-select:text}"
            + ".doc{max-width:42em;font-size:17px;line-height:1.65;color:" + on
            + ";overflow-wrap:break-word}"
            + ".doc p{margin:0 0 .9em}"
            + ".doc .hd{color:" + on + ";line-height:1.3;margin:1.4em 0 .5em;"
            + "text-transform:none;letter-spacing:0;font-weight:600}"
            + ".doc h2.hd{font-size:1.45em}.doc h3.hd{font-size:1.25em}"
            + ".doc h4.hd,.doc h5.hd,.doc h6.hd{font-size:1.08em}"
            + ".doc a{color:" + lit + "}"
            + ".doc strong{color:" + on + "}"
            + ".doc em{color:" + soft + "}"
            + ".doc ul,.doc ol{padding-left:1.3em;margin:0 0 .9em}"
            + ".doc li{margin:.25em 0}"
            + ".doc li::marker{color:" + lit + "}"
            + ".doc blockquote{margin:0 0 .9em;padding:.2em 0 .2em 1em;border-left:3px solid "
            + lit + ";color:" + soft + "}"
            + ".doc code{font-family:monospace;font-size:.88em;padding:.1em .35em;"
            + "border-radius:6px;background:" + high + "}"
            + ".doc pre{white-space:pre-wrap;margin:0 0 1em}"
            + ".doc pre.code{white-space:pre;overflow-x:auto;font-family:monospace;"
            + "font-size:13px;line-height:1.5;padding:14px 16px;border-radius:16px;background:"
            + high + "}"
            + ".doc pre.prose{font-family:inherit}"
            + ".doc hr{border:0;border-top:1px solid " + high + ";margin:1.6em 0}"
            + ".doc .wide{overflow-x:auto;margin:0 0 1em}"
            + ".doc table{border-collapse:collapse;font-size:15px}"
            + ".doc th,.doc td{padding:6px 12px;border-bottom:1px solid " + high
            + ";text-align:left;vertical-align:top}"
            + ".doc th{color:" + faint + ";font-weight:500}"
            + ".doc .box{color:" + lit + "}"
            + ".doc .pic{color:" + faint + ";font-style:italic}"));
        if (key != null) {
            b.append("<div class=acts style='margin:0 0 18px'>")
                .append("<a class=pill href='nixie:grab?do=hand&k=")
                .append(android.net.Uri.encode(key)).append("'>")
                .append(safe(Words.s("open_app"))).append("</a></div>");
        }
        b.append("<div class=doc>").append(body).append("</div>");
        return b.append("</body></html>").toString();
    }

    /**
     * Forgiving search, in the page: every word of the query must meet a
     * word of the item, allowing for case, accents, a grammatical ending,
     * a typo or two by length, Latin for Cyrillic and back, the wrong
     * keyboard layout, and a stuck initial before a name.
     */
    private static String fuzzy() {
        return "var RU='\\u0430\\u0431\\u0432\\u0433\\u0434\\u0435\\u0451\\u0436\\u0437\\u0438\\u0439\\u043a\\u043b\\u043c\\u043d\\u043e\\u043f\\u0440\\u0441\\u0442\\u0443\\u0444\\u0445\\u0446\\u0447\\u0448\\u0449\\u044a\\u044b\\u044c\\u044d\\u044e\\u044f',"
            + "LA=['a','b','v','g','d','e','e','zh','z','i','i','k','l','m','n','o','p','r','s','t',"
            + "'u','f','h','ts','ch','sh','sch','','y','','e','yu','ya'],"
            + "KEN=\"qwertyuiop[]asdfghjkl;'zxcvbnm,.`\",KRU='\\u0439\\u0446\\u0443\\u043a\\u0435\\u043d\\u0433\\u0448\\u0449\\u0437\\u0445\\u044a\\u0444\\u044b\\u0432\\u0430\\u043f\\u0440\\u043e\\u043b\\u0434\\u0436\\u044d\\u044f\\u0447\\u0441\\u043c\\u0438\\u0442\\u044c\\u0431\\u044e\\u0451';"
            + "function nz(s){return(s||'').toLowerCase().replace(/\\u0451/g,'\\u0435').normalize('NFD')"
            + ".replace(/[\\u0300-\\u036f]/g,'').replace(/[^\\p{L}\\p{N}]+/gu,' ').trim()}"
            + "function lat(w){var o='';for(var i=0;i<w.length;i++){var k=RU.indexOf(w[i]);"
            + "o+=k<0?w[i]:LA[k]}return o}"
            + "function swap(w){var o='',a=0,b=0;for(var i=0;i<w.length;i++){var k=KEN.indexOf(w[i]);"
            + "if(k>=0){o+=KRU[k];a++}else{k=KRU.indexOf(w[i]);if(k>=0){o+=KEN[k];b++}else o+=w[i]}}"
            + "return o}"
            + "function dl(a,b){var m=a.length,n=b.length,d=[];for(var i=0;i<=m;i++){d[i]=[i]}"
            + "for(var j=0;j<=n;j++)d[0][j]=j;for(i=1;i<=m;i++)for(j=1;j<=n;j++){"
            + "var c=a[i-1]==b[j-1]?0:1;d[i][j]=Math.min(d[i-1][j]+1,d[i][j-1]+1,d[i-1][j-1]+c);"
            + "if(i>1&&j>1&&a[i-1]==b[j-2]&&a[i-2]==b[j-1])d[i][j]=Math.min(d[i][j],d[i-2][j-2]+c)}"
            + "return d[m][n]}"
            /* Typos are rarely in the first letters: two are forgiven in a
               middle-length word only when its start is right. */
            + "function room(v,w){var n=v.length;if(n<=3)return 0;if(n==4)return 1;"
            + "if(n<=7)return v.slice(0,3)==w.slice(0,3)?2:1;return 2}"
            + "function meets(v,w){if(!v)return true;if(w.indexOf(v)==0)return true;"
            + "var r=room(v,w);if(r==0)return false;"
            + "if(v.length>=5&&w.indexOf(v.slice(0,v.length-1))==0)return true;"
            + "if(dl(v,w)<=r)return true;return w.length>v.length&&dl(v,w.slice(0,v.length))<=r}"
            /* An initial stuck to a name shows as capitals running into a
               lower-case word. */
            + "function forms(t,raw){var f=[t,lat(t),swap(t),lat(swap(t))];"
            + "if(t.length>=5&&/^\\p{Lu}{2,}\\p{Ll}/u.test(raw)){"
            + "f.push(t.slice(1));f.push(lat(t.slice(1)))}return f}"
            + "function words(text){var ws=nz(text).split(' '),out=[];"
            + "for(var i=0;i<ws.length;i++){if(ws[i]){out.push(ws[i]);out.push(lat(ws[i]))}}return out}"
            + "function hit(query,text){var raw=(query||'').trim().split(/\\s+/),"
            + "q=nz(query).split(' ').filter(Boolean);if(!q.length)return true;"
            + "var ws=words(text);for(var i=0;i<q.length;i++){var fs=forms(q[i],raw[i]||''),ok=false;"
            + "for(var k=0;k<fs.length&&!ok;k++)for(var j=0;j<ws.length&&!ok;j++)"
            + "if(meets(fs[k],ws[j]))ok=true;if(!ok)return false}return true}"
            + "function sift(input,rows){input.addEventListener('input',function(){"
            + "var v=input.value;for(var i=0;i<rows.length;i++){rows[i].style.display="
            + "hit(v,rows[i].getAttribute('data-text'))?'':'none'}})}";
    }

    /**
     * The news: the reader's feeds, newest first, what is hidden already
     * taken out. A card for the state of things, a search that forgives,
     * the topics to hide, and the items, each opening its article.
     */
    public static String news(java.util.List<Wire.Item> items, int feeds, long updated,
                              java.util.Set<String> hidden, String[] topics, boolean busy) {
        String faint = Tone.hex(Tone.faint());
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("news"), chips()
            + ".kit{background:" + Tone.hex(Tone.container())
            + ";border-radius:28px;padding:16px 18px 6px;margin:0 0 16px}"
            + ".state{font-size:14px;color:" + faint + ";margin:0 2px 4px}"
            + "input.find{margin:0 0 12px}"
            + ".hideline{font-size:14px;color:" + faint + ";margin:2px 2px 12px;"
            + "list-style:none;cursor:pointer}"
            + "details.hide summary::-webkit-details-marker{display:none}"
            + "details.hide summary::after{content:' \u25BE'}"
            + "details.hide[open] summary::after{content:' \u25B4'}"
            + "a.item{display:block;text-decoration:none;background:" + Tone.hex(Tone.container())
            + ";border-radius:22px;padding:14px 18px;margin:0 0 8px;color:"
            + Tone.hex(Tone.onSurface()) + "}"
            + "a.item .src{font-size:12px;color:" + faint + ";margin-bottom:4px}"
            + "a.item .ttl{font-size:17px;line-height:1.35}"
            + "a.item .gist{font-size:14px;line-height:1.45;margin-top:6px;color:"
            + Tone.hex(Tone.onVariant()) + ";display:-webkit-box;-webkit-line-clamp:3;"
            + "-webkit-box-orient:vertical;overflow:hidden}"));
        b.append("<div class=kit><p class=state>");
        if (busy) {
            b.append(safe(Words.s("wait")));
        } else if (updated > 0) {
            b.append(safe(Words.s("updated"))).append(' ').append(stampOf(updated));
        }
        b.append(" \u00B7 ").append(safe(Words.s("feeds_n"))).append(' ').append(feeds)
            .append("</p><div class=acts>");
        if (feeds > 0 && !busy) {
            b.append("<a class='pill go' href='nixie:newsrefresh'>")
                .append(safe(Words.s("refresh"))).append("</a>");
        }
        b.append("<a class=pill href='nixie:feeds'>").append(safe(Words.s("feeds")))
            .append("</a></div></div>");

        if (feeds == 0) {
            b.append("<p style='color:").append(faint).append("'>")
                .append(safe(Words.s("no_feeds"))).append("</p></body></html>");
            return b.toString();
        }

        b.append("<input class=find id=q placeholder='").append(safe(Words.s("search_news")))
            .append("'>");
        /* The topics fold away: set once, they need not stand over the news. */
        b.append("<details class=hide><summary class=hideline>")
            .append(safe(Words.s("hide_topics")));
        if (!hidden.isEmpty()) {
            b.append(" \u00B7 ").append(hidden.size());
        }
        b.append("</summary><div class=chips>");
        for (int i = 0; i < topics.length; i++) {
            boolean on = hidden.contains(topics[i]);
            b.append("<a class='chip").append(on ? " on" : "").append("' href='nixie:topic?id=")
                .append(topics[i]).append("&on=").append(on ? 0 : 1).append("'>")
                .append(safe(Words.s(topicKey(topics[i])))).append("</a>");
        }
        b.append("</div></details>");

        if (items.isEmpty() && !busy) {
            b.append("<p style='color:").append(faint).append("'>")
                .append(safe(Words.s("no_news"))).append("</p>");
        }
        for (int i = 0; i < items.size(); i++) {
            Wire.Item it = items.get(i);
            b.append("<a class=item data-text='").append(safe(it.title + " " + it.gist + " "
                + it.source)).append("' href='nixie:newsopen?u=")
                .append(android.net.Uri.encode(it.link)).append("'>")
                .append("<div class=src>").append(safe(it.source));
            if (it.when > 0) {
                b.append(" \u00B7 ").append(stampOf(it.when));
            }
            b.append("</div><div class=ttl>").append(safe(it.title)).append("</div>");
            if (it.gist.length() > 0 && !it.gist.equals(it.title)) {
                b.append("<div class=gist>").append(safe(it.gist)).append("</div>");
            }
            b.append("</a>");
        }
        b.append("<script>(function(){").append(fuzzy())
            .append("sift(document.getElementById('q'),document.querySelectorAll('a.item'))")
            .append("})()</script></body></html>");
        return b.toString();
    }

    /** A topic's word in the dictionary. */
    static String topicKey(String id) {
        return "topic_" + ("sexual-misconduct".equals(id) ? "misconduct" : id);
    }

    /** Today by the clock, earlier days by the date, both in figures. */
    private static String stampOf(long when) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar at = java.util.Calendar.getInstance();
        at.setTimeInMillis(when);
        boolean today = now.get(java.util.Calendar.YEAR) == at.get(java.util.Calendar.YEAR)
            && now.get(java.util.Calendar.DAY_OF_YEAR) == at.get(java.util.Calendar.DAY_OF_YEAR);
        return new java.text.SimpleDateFormat(today ? "HH:mm" : "d.MM HH:mm", java.util.Locale.ROOT)
            .format(new java.util.Date(when));
    }

    /**
     * The reader's feeds and where more come from: an address typed in, the
     * site in front, and the catalogue by subject and place.
     */
    public static String feeds(java.util.List<Wire.Feed> mine,
                               java.util.List<Wire.Rubric> catalogue,
                               java.util.Map<String, Integer> taken, boolean site) {
        String faint = Tone.hex(Tone.faint());
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("feeds"), ".kit{background:" + Tone.hex(Tone.container())
            + ";border-radius:28px;padding:16px 18px 6px;margin:0 0 18px}"
            + ".cnt{flex:none;font-size:13px;color:" + faint + ";margin-left:auto}"
            + ".cnt.lit{color:" + Tone.hex(Tone.primary()) + "}"
            + ".row .grow{flex:1;min-width:0}"
            + "input.find{margin:0 0 12px}"));
        b.append("<div class=kit><label>").append(safe(Words.s("feed_address"))).append("</label>")
            .append("<input id=addr inputmode=url>")
            .append("<div class=acts><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("var v=document.getElementById('addr').value.trim();if(!v)return;")
            .append("if(!/^https?:/i.test(v))v='https://'+v;")
            .append("location.href='nixie:feedurl?u='+encodeURIComponent(v)\">")
            .append(safe(Words.s("add_feed"))).append("</a>");
        if (site) {
            b.append("<a class=pill href='nixie:feedsite'>").append(safe(Words.s("site_feed")))
                .append("</a>");
        }
        b.append("</div></div>");

        b.append("<h2>").append(safe(Words.s("my_feeds"))).append(" \u00B7 ").append(mine.size())
            .append("</h2>");
        for (int i = 0; i < mine.size(); i++) {
            Wire.Feed f = mine.get(i);
            String host = Wire.host(f.url);
            b.append("<div class=row><div class='card grow'><span class=plate>")
                .append(safe(host.length() > 0 ? host.substring(0, 1) : "?"))
                .append("</span><span class=two><span class=name>")
                .append(safe(f.title.length() > 0 ? f.title : host))
                .append("</span><span class=host>").append(safe(host))
                .append(f.shelf.length() > 0 ? " \u00B7 " + safe(f.shelf) : "")
                .append("</span></span></div><a class=drop href='nixie:feeddrop?u=")
                .append(android.net.Uri.encode(f.url)).append("'>&#215;</a></div>");
        }

        b.append("<h2>").append(safe(Words.s("catalogue"))).append("</h2>");
        b.append("<input class=find id=q placeholder='").append(safe(Words.s("find")))
            .append("'>");
        for (int i = 0; i < catalogue.size(); i++) {
            Wire.Rubric r = catalogue.get(i);
            Integer had = taken.get(r.name);
            b.append("<a class=card data-text='").append(safe(r.name))
                .append("' href='nixie:feedcat?i=").append(i).append("'>")
                .append("<span class=two><span class=name>").append(safe(r.name))
                .append("</span></span><span class='cnt").append(had != null ? " lit" : "")
                .append("'>").append(had != null ? had + " / " : "").append(r.feeds.size())
                .append("</span></a>");
        }
        b.append("<script>(function(){").append(fuzzy())
            .append("sift(document.getElementById('q'),document.querySelectorAll('a.card[data-text]'))")
            .append("})()</script></body></html>");
        return b.toString();
    }

    /** One subject or place of the catalogue, feed by feed. */
    public static String rubric(Wire.Rubric r, int index, java.util.Set<String> mine) {
        StringBuilder b = new StringBuilder();
        b.append(head(r.name, ".row .grow{flex:1;min-width:0}"
            + "a.drop.on{background:" + Tone.hex(Tone.primary()) + ";color:"
            + Tone.hex(Tone.onAccent()) + "}"));
        int had = 0;
        for (String u : r.feeds) {
            if (mine.contains(u)) {
                had++;
            }
        }
        b.append("<div class=acts>");
        if (had < r.feeds.size()) {
            b.append("<a class='pill go' href='nixie:feedall?i=").append(index).append("'>")
                .append(safe(Words.s("add_all"))).append("</a>");
        }
        if (had > 0) {
            b.append("<a class=pill href='nixie:feednone?i=").append(index).append("'>")
                .append(safe(Words.s("drop_all"))).append("</a>");
        }
        b.append("</div>");
        for (String u : r.feeds) {
            boolean on = mine.contains(u);
            String host = Wire.host(u);
            String path = u.replaceFirst("^https?://[^/]+", "");
            b.append("<div class=row><div class='card grow'><span class=plate>")
                .append(safe(host.length() > 0 ? host.substring(0, 1) : "?"))
                .append("</span><span class=two><span class=name>").append(safe(host))
                .append("</span><span class=host>").append(safe(path)).append("</span></span></div>")
                .append("<a class='drop").append(on ? " on" : "").append("' href='nixie:")
                .append(on ? "feeddrop" : "feedadd").append("?u=").append(android.net.Uri.encode(u))
                .append("&c=").append(android.net.Uri.encode(r.name)).append("&i=").append(index)
                .append("'>").append(on ? "&#10003;" : "+").append("</a></div>");
        }
        return b.append("</body></html>").toString();
    }

    /**
     * The pages a start opens. The first is also where a new tab goes, so
     * it is the one thing that can be moved: any other page can take its
     * place in one press.
     */
    public static String homes(java.util.List<String> pages, boolean here) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("home_pages"), ".row .grow{flex:1;min-width:0}"
            + ".first{font-size:12px;color:" + Tone.hex(Tone.primary()) + ";margin-left:8px}"));
        b.append("<p class=quietline>").append(safe(Words.s("home_what"))).append("</p>");
        b.append("<div class=kit style='margin:0 0 18px'><label>")
            .append(safe(Words.s("page_address"))).append("</label>")
            .append("<input id=addr inputmode=url>")
            .append("<div class=acts><a class='pill go' href='javascript:void(0)' onclick=\"")
            .append("var v=document.getElementById('addr').value.trim();if(!v)return;")
            .append("if(!/^https?:/i.test(v))v='https://'+v;")
            .append("location.href='nixie:homeadd?u='+encodeURIComponent(v)\">")
            .append(safe(Words.s("add_feed"))).append("</a>");
        if (here) {
            b.append("<a class=pill href='nixie:homehere'>").append(safe(Words.s("add_page")))
                .append("</a>");
        }
        b.append("</div></div>");
        for (int i = 0; i < pages.size(); i++) {
            String url = pages.get(i);
            b.append("<div class=row>");
            if (i == 0) {
                b.append("<div class='card grow'><span class=two><span class=name>")
                    .append(safe(bare(url))).append("</span><span class=host>")
                    .append(safe(Words.s("first_page"))).append("</span></span></div>");
            } else {
                b.append("<a class='card grow' href='nixie:homefirst?u=")
                    .append(android.net.Uri.encode(url)).append("'>")
                    .append("<span class=two><span class=name>").append(safe(bare(url)))
                    .append("</span><span class=host>").append(safe(Words.s("make_first")))
                    .append("</span></span></a>");
            }
            b.append("<a class=drop href='nixie:homedrop?u=")
                .append(android.net.Uri.encode(url)).append("'>&#215;</a></div>");
        }
        return b.append("</body></html>").toString();
    }

    /** An address as a person reads it on a card: no scheme, no trailing slash. */
    private static String bare(String url) {
        String t = url.replaceFirst("^https?://", "").replaceFirst("^www\\.", "");
        return t.endsWith("/") ? t.substring(0, t.length() - 1) : t;
    }

    /** Carrying the browser over: a copy out, a copy in, and what is and is not in it. */
    public static String carry() {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("carry"), ".say{font-size:14px;line-height:1.5;margin:14px 2px 0;"
            + "color:" + Tone.hex(Tone.faint()) + "}"));
        b.append("<p class=quietline>").append(safe(Words.s("carry_what"))).append("</p>");
        b.append("<div class=acts>")
            .append("<a class='pill go' href='nixie:carrysave'>")
            .append(safe(Words.s("carry_save"))).append("</a>")
            .append("<a class=pill href='nixie:carrysend'>")
            .append(safe(Words.s("carry_send"))).append("</a>")
            .append("<a class=pill href='nixie:carryload'>")
            .append(safe(Words.s("carry_load"))).append("</a></div>");
        b.append("<p class=say>").append(safe(Words.s("carry_note"))).append("</p>");
        b.append("<p class=say>").append(safe(Words.s("carry_auto"))).append(" ")
            .append(safe(Carry.SHELF)).append("</p>");
        return b.append("</body></html>").toString();
    }

    /** A document that cannot be read here, with the way to read it elsewhere. */
    public static String unread(String name, String key) {
        StringBuilder b = new StringBuilder();
        b.append(head(name, "h1{font-size:18px;overflow-wrap:anywhere}"));
        b.append("<p style='color:").append(Tone.hex(Tone.faint())).append("'>")
            .append(safe(Words.s("unreadable"))).append("</p>");
        if (key != null) {
            b.append("<div><a class='pill go' href='nixie:grab?do=hand&k=")
                .append(android.net.Uri.encode(key)).append("'>")
                .append(safe(Words.s("open_app"))).append("</a></div>");
        }
        return b.append("</body></html>").toString();
    }

    /** A word made safe inside a single-quoted script string. */
    private static String quoted(String word) {
        return word.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static String ink(boolean something) {
        return something ? Tone.hex(Tone.primary()) : Tone.hex(Tone.faint());
    }

    private static String kept(String mark, String name, String value) {
        return "<div class=day2><span class=mark>" + mark + "</span><span class=when>"
            + safe(name) + "</span><span class=hot>" + safe(value) + "</span></div>";
    }

    /** A size in the two units anyone needs here; the units come from the dictionary. */
    private static String size(long bytes) {
        if (bytes <= 0) {
            return "0";
        }
        if (bytes < 1024L * 1024L) {
            return Math.max(1L, Math.round(bytes / 1024.0)) + " " + Words.s("kb");
        }
        double mb = bytes / (1024.0 * 1024.0);
        return (mb < 10 ? String.valueOf(Math.round(mb * 10) / 10.0) : String.valueOf(Math.round(mb)))
            + " " + Words.s("mb");
    }

    /**
     * How it all works, in the dictionary's words, so it reads in whatever
     * language the rest of the browser does. It is changed in the same build
     * as the thing it describes.
     */
    public static String help(String name, String version) {
        String[] parts = {"bar", "tabs", "page", "menu", "marks", "home", "news", "files",
            "look", "weather", "bench", "lang", "carry", "log"};
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("help"), ".said2{font-size:15px;line-height:1.6;margin:0;color:"
            + Tone.hex(Tone.onVariant()) + "}.mark2{font-size:12px;margin:30px 0 0;"
            + "text-align:center;color:" + Tone.hex(Tone.faint()) + "}"));
        for (int i = 0; i < parts.length; i++) {
            b.append("<h2>").append(safe(Words.s("help_" + parts[i] + "_h"))).append("</h2>")
                .append("<p class=said2>").append(safe(Words.s("help_" + parts[i])))
                .append("</p>");
        }
        b.append("<p class=mark2>").append(safe(name)).append(" ").append(safe(version))
            .append("</p>");
        return b.append("</body></html>").toString();
    }

    /** Everything that happened, newest first, with what to do about it. */
    public static String log(String text) {
        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("log")));
        b.append("<div class=acts>")
            .append("<a class='pill go' href='nixie:keep'>").append(safe(Words.s("save")))
            .append("</a><a class=pill href='nixie:copy'>").append(safe(Words.s("copy")))
            .append("</a><a class=pill href='nixie:wipe'>").append(safe(Words.s("clear")))
            .append("</a></div>");
        b.append("<pre class=log>").append(safe(text)).append("</pre>");
        return b.toString();
    }

    private static String host(String pattern) {
        try {
            String found = android.net.Uri.parse(pattern).getHost();
            if (found == null) {
                return "";
            }
            return found.startsWith("www.") ? found.substring(4) : found;
        } catch (Exception broken) {
            return "";
        }
    }

    /** The shell every screen of the browser shares. */
    private static String head(String title) {
        return head(title, "");
    }

    private static String head(String title, String extra) {
        StringBuilder b = new StringBuilder();
        b.append("<!doctype html><html><head><meta charset=utf-8>")
            .append("<meta name=format-detection content='telephone=no,date=no,address=no'>")
            .append("<meta name=viewport ")
            .append("content='width=device-width,initial-scale=1'><style>")
            /* Our own screens are not for picking up by hand: a caret and a
               bar of somebody else's making over a list of settings is an
               artefact, not a feature. The log and the fields still are. */
            .append("*{box-sizing:border-box;-webkit-user-select:none;user-select:none;")
            .append("-webkit-tap-highlight-color:transparent}")
            .append("pre,input,textarea{-webkit-user-select:text;user-select:text}")
            .append("body{margin:0;padding:26px 20px 90px;background:")
            .append(Tone.hex(Tone.surface())).append(";color:")
            .append(Tone.hex(Tone.onSurface())).append(";font:16px/1.5 sans-serif}")
            .append("h1{font-size:30px;font-weight:400;margin:6px 0 22px}")
            .append("h2{font-size:13px;font-weight:400;color:").append(Tone.hex(Tone.faint()))
            .append(";margin:30px 0 10px}")
            .append("input{width:100%;background:").append(Tone.hex(Tone.container()))
            .append(";border:1px solid ").append(Tone.hex(Tone.containerHigh()))
            .append(";border-radius:22px;padding:13px 18px;color:")
            .append(Tone.hex(Tone.onSurface())).append(";font-size:16px}")
            .append("a.card,div.card{display:flex;align-items:center;gap:14px;text-decoration:none;")
            .append("background:").append(Tone.hex(Tone.container()))
            .append(";border:2px solid transparent;border-radius:30px;")
            .append("padding:12px 20px;margin-bottom:9px}")
            .append("a.card.here{background:").append(Tone.hex(Tone.containerHigh()))
            .append(";border-color:").append(Tone.hex(Tone.primary())).append("}")
            .append(".plate{width:34px;height:34px;border-radius:50%;flex:none;display:flex;")
            .append("align-items:center;justify-content:center;font-size:16px;background:")
            .append(Tone.hex(Tone.primary())).append(";color:")
            .append(Tone.hex(Tone.onAccent())).append("}")
            .append(".two{display:flex;flex-direction:column;min-width:0}")
            .append(".name{display:-webkit-box;-webkit-line-clamp:2;")
            .append("-webkit-box-orient:vertical;overflow:hidden;font-size:17px;color:").append(Tone.hex(Tone.onSurface())).append("}")
            .append(".host{font-size:12px;color:").append(Tone.hex(Tone.faint())).append("}")
            .append("a.pill{display:inline-block;background:")
            .append(Tone.hex(Tone.containerHigh())).append(";color:")
            .append(Tone.hex(Tone.onSurface()))
            .append(";border-radius:24px;padding:13px 22px;margin:14px 8px 0 0;")
            .append("text-decoration:none;font-size:16px}")
            .append("a.go{background:").append(Tone.hex(Tone.primary())).append(";color:")
            .append(Tone.hex(Tone.onAccent())).append("}")
            .append("label{display:block;font-size:12px;margin:16px 0 4px;color:")
            .append(Tone.hex(Tone.faint())).append("}")
            .append("pre{white-space:pre-wrap;margin:0;font:14px/1.5 sans-serif;color:")
            .append(Tone.hex(Tone.onVariant())).append("}")
            .append(".plate.pale{background:").append(Tone.hex(Tone.containerHigh()))
            .append(";color:").append(Tone.hex(Tone.faint())).append("}")
            .append("a.head{text-decoration:none;display:flex;align-items:flex-end;")
            .append("gap:16px;margin:0 0 22px;")
            .append("padding:20px 22px;border-radius:34px;background:")
            .append(Tone.hex(Tone.container())).append("}")
            .append("a.wire{text-decoration:none;display:flex;align-items:center;gap:12px;")
            .append("margin:0 0 22px;padding:16px 22px;border-radius:30px;background:")
            .append(Tone.hex(Tone.container())).append("}")
            .append("a.wire .two{flex:1;min-width:0}")
            .append("a.wire .name{font-size:17px}")
            .append(".flock{display:flex;width:26px;height:26px}")
            .append(".flock svg{width:26px;height:26px}")
            .append(".seed{width:22px;height:22px;margin-left:-8px;border-radius:50%;")
            .append("display:flex;align-items:center;justify-content:center;font-size:11px;")
            .append("border:2px solid ").append(Tone.hex(Tone.container())).append(";background:")
            .append(Tone.hex(Tone.containerHigh())).append(";color:")
            .append(Tone.hex(Tone.onVariant())).append("}")
            .append(".count{margin-left:10px;font-size:30px;line-height:1;color:")
            .append(Tone.hex(Tone.primary())).append("}")
            .append(".now{display:flex;flex-direction:column;flex:1;min-width:0}")
            .append(".clock{font-size:52px;line-height:1;letter-spacing:-2px;color:")
            .append(Tone.hex(Tone.onSurface())).append("}")
            .append(".day{font-size:13px;margin-top:8px;color:")
            .append(Tone.hex(Tone.faint())).append("}")
            .append(".side{display:flex;flex-direction:column;align-items:flex-end;gap:12px}")
            .append(".warm{font-size:28px;line-height:1;color:")
            .append(Tone.hex(Tone.primary())).append("}")
            .append(".power{display:flex;align-items:center;gap:9px}")
            .append(".cell{position:relative;display:block;width:58px;height:10px;")
            .append("border-radius:5px;overflow:hidden;background:")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append(".juice{position:absolute;left:0;top:0;bottom:0;border-radius:5px;")
            .append("background:").append(Tone.hex(Tone.primary())).append("}")
            .append(".percent{font-size:12px;color:").append(Tone.hex(Tone.onVariant()))
            .append("}")
            .append(".wall{border-radius:30px;padding:22px;margin-bottom:8px;")
            .append("background:repeating-linear-gradient(135deg,")
            .append(Tone.hex(Tone.containerHigh())).append(" 0 14px,")
            .append(Tone.hex(Tone.container())).append(" 14px 28px)}")
            .append(".sample{display:flex;align-items:center;border-radius:24px;")
            .append("padding:18px 20px;background:").append(Tone.hex(Tone.surface())).append("}")
            .append(".stime{flex:1;font-size:30px;color:")
            .append(Tone.hex(Tone.onSurface())).append("}")
            .append(".sorb{width:40px;height:40px;border-radius:50%;background:")
            .append(Tone.hex(Tone.primary())).append("}")
            .append("input[type=range]{-webkit-appearance:none;width:100%;height:44px;")
            .append("border-radius:22px;outline:none;border:1px solid ")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append("input[type=range]::-webkit-slider-thumb{-webkit-appearance:none;")
            .append("width:34px;height:34px;border-radius:50%;background:")
            .append(Tone.hex(Tone.onSurface())).append(";border:2px solid ")
            .append(Tone.hex(Tone.faint())).append("}")
            .append("img.face{width:34px;height:34px;border-radius:9px;flex:none}")
            .append(".quietline{font-size:14px;margin:4px 0 0;color:")
            .append(Tone.hex(Tone.faint())).append("}")
            .append(".day2{display:flex;align-items:center;gap:14px;padding:14px 20px;")
            .append("border-radius:26px;margin-bottom:8px;background:")
            .append(Tone.hex(Tone.container())).append("}")
            .append(".mark svg{width:26px;height:26px;vertical-align:-6px}")
            .append(".when{flex:1;font-size:17px;color:")
            .append(Tone.hex(Tone.onSurface())).append("}")
            .append(".hot{font-size:18px;color:").append(Tone.hex(Tone.onSurface())).append("}")
            .append(".cold{font-size:18px;width:52px;text-align:right;color:")
            .append(Tone.hex(Tone.faint())).append("}")
            .append(".acts{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px}")
            .append("pre.log{font:11px/1.45 monospace;white-space:pre-wrap;")
            .append("word-break:break-all;color:").append(Tone.hex(Tone.onVariant()))
            .append(";background:").append(Tone.hex(Tone.container()))
            .append(";border-radius:20px;padding:16px}")
            .append(".row{display:flex;align-items:center;gap:8px}")
            .append(".row a.card{flex:1;min-width:0}")
            .append("a.drop{flex:none;width:44px;height:44px;border-radius:50%;display:flex;")
            .append("align-items:center;justify-content:center;text-decoration:none;")
            .append("font-size:20px;background:").append(Tone.hex(Tone.container()))
            .append(";color:").append(Tone.hex(Tone.faint())).append("}")
            .append("pre.fine{font-size:11px;line-height:1.6;color:")
            .append(Tone.hex(Tone.faint())).append("}")
            .append("a.drop svg{width:20px;height:20px}")
            .append("a.drop.on{background:").append(Tone.hex(Tone.primary())).append("}")
            .append(glow())
            .append(extra)
            .append("</style></head><body>")
            .append("<div id=glow><span class=blob id=b1 style='background:")
            .append(Tone.hex(Tone.lit(0.52f, 0.95f))).append("'></span>")
            .append("<span class=blob id=b2 style='background:")
            .append(Tone.hex(Tone.lit(0.42f, 0.8f))).append("'></span>")
            .append("<span class=blob id=b3 style='background:")
            .append(Tone.hex(Tone.lit(0.34f, 0.7f))).append("'></span></div>")
            .append("<div id=veil></div>")
            .append("<h1>").append(safe(title)).append("</h1>");
        return b.toString();
    }

    /** The colour page: three bands and a veil, mixed under the thumb. */
    public static String look(float hue, float sat, float val, int solid, int ground,
                              boolean night, int zoom, int board, boolean full, boolean dim) {
        StringBuilder rules = new StringBuilder();
        rules            .append(".pair{display:flex;gap:14px;margin:0 0 22px}")
            .append("a.orb{width:66px;height:66px;border-radius:50%;display:flex;")
            .append("align-items:center;justify-content:center;font-size:27px;")
            .append("text-decoration:none;background:").append(Tone.hex(Tone.containerHigh()))
            .append(";border:2px solid transparent}")
            .append("a.orb.on{border-color:").append(Tone.hex(Tone.primary())).append("}")
            .append("#sample{margin:10px 2px 24px;line-height:1.5;color:")
            .append(Tone.hex(Tone.onVariant())).append("}")
            .append("#show{height:96px;border-radius:30px;display:flex;align-items:center;")
            .append("justify-content:center;font-size:19px;margin:8px 0 6px}")
            .append("input[type=range]{-webkit-appearance:none;width:100%;height:44px;")
            .append("border-radius:22px;outline:none;border:1px solid ")
            .append(Tone.hex(Tone.containerHigh())).append("}")
            .append("input[type=range]::-webkit-slider-thumb{-webkit-appearance:none;")
            .append("width:34px;height:34px;border-radius:50%;background:")
            .append(Tone.hex(Tone.onSurface())).append(";border:2px solid ")
            .append(Tone.hex(Tone.faint())).append("}");

        rules.append(chips());

        StringBuilder b = new StringBuilder();
        b.append(head(Words.s("look"), rules.toString()));
        b.append("<div class=pair>")
            .append("<a class='orb").append(night ? "" : " on")
            .append("' href='nixie:mode?v=day'>&#9728;&#65039;</a>")
            .append("<a class='orb").append(night ? " on" : "")
            .append("' href='nixie:mode?v=night'>&#127769;</a></div>");
        b.append("<div id=show>").append(safe(Words.s("accent"))).append("</div>");
        b.append("<label>").append(safe(Words.s("hue")))
            .append("</label><input id=h type=range min=0 max=360 value='")
            .append(Math.round(hue)).append("'>");
        b.append("<label>").append(safe(Words.s("richness")))
            .append("</label><input id=s type=range min=0 max=100 value='")
            .append(Math.round(sat * 100f)).append("'>");
        b.append("<label>").append(safe(Words.s("brightness")))
            .append("</label><input id=v type=range min=40 max=100 value='")
            .append(Math.round(val * 100f)).append("'>");
        b.append("<label>").append(safe(Words.s("solidity")))
            .append("</label><input id=a type=range min=55 max=100 value='")
            .append(solid).append("'>");
        /* The ground: from the old near black to a deep colour of the accent's
           own hue. The page itself shows it while the finger moves. */
        b.append("<label>").append(safe(Words.s("ground")))
            .append("</label><input id=g type=range min=0 max=100 value='")
            .append(ground).append("'>");

        /* A size is a size of something: the words move while the finger does. */
        b.append("<label>").append(safe(Words.s("text_size")))
            .append("</label><input id=z type=range min=70 max=200 value='")
            .append(zoom).append("'>");
        b.append("<p id=sample>").append(safe(Words.s("sample"))).append("</p>");

        /* Two ways to be dark, and they are not the same: some sites write a
           dark face they never read themselves. */
        if (night) {
            b.append("<h2>").append(safe(Words.s("at_night"))).append("</h2><div class=acts>")
                .append("<a class='pill").append(dim ? "" : " go")
                .append("' href='nixie:dim?v=site'>").append(safe(Words.s("night_by_site")))
                .append("</a>")
                .append("<a class='pill").append(dim ? " go" : "")
                .append("' href='nixie:dim?v=ours'>").append(safe(Words.s("night_by_us")))
                .append("</a></div><p class=quietline>")
                .append(safe(Words.s("night_what"))).append("</p>");
        }
        b.append("<h2>").append(safe(Words.s("full_screen"))).append("</h2><div class=acts>")
            .append("<a class='pill").append(full ? " go" : "")
            .append("' href='nixie:full?v=on'>").append(safe(Words.s("on"))).append("</a>")
            .append("<a class='pill").append(full ? "" : " go")
            .append("' href='nixie:full?v=off'>").append(safe(Words.s("off"))).append("</a>")
            .append("</div><p class=quietline>").append(safe(Words.s("full_what")))
            .append("</p>");
        b.append("<label>").append(safe(Words.s("widget"))).append("</label>");
        b.append("<input id=w type=range min=15 max=100 value='").append(board)
            .append("'>");

        /* No save button. A slider that has come to rest under the finger has
           already said everything a button would ask it to repeat. */

        b.append("<script>")
            .append("function mix(H,S,V){S/=100;V/=100;var C=V*S,X=C*(1-Math.abs((H/60)%2-1)),")
            .append("m=V-C,r,g,bl;")
            .append("if(H<60){r=C;g=X;bl=0}else if(H<120){r=X;g=C;bl=0}")
            .append("else if(H<180){r=0;g=C;bl=X}else if(H<240){r=0;g=X;bl=C}")
            .append("else if(H<300){r=X;g=0;bl=C}else{r=C;g=0;bl=X}")
            .append("return 'rgb('+Math.round((r+m)*255)+','+Math.round((g+m)*255)+',' ")
            .append("+Math.round((bl+m)*255)+')'}")
            .append("function paint(){var c=mix(+h.value,+s.value,+v.value);")
            .append("var box=document.getElementById('show');box.style.background=c;")
            .append("box.style.color=(+v.value>70&&+s.value<80)?'#120D00':'#F6F4F0';")
            .append("h.style.background='linear-gradient(90deg,#f00,#ff0,#0f0,#0ff,#00f,#f0f,#f00)';")
            .append("s.style.background='linear-gradient(90deg,#888,'+mix(+h.value,100,+v.value)+')';")
            .append("v.style.background='linear-gradient(90deg,#000,'+mix(+h.value,+s.value,100)+')';")
            .append("var b1=document.getElementById('b1'),b2=document.getElementById('b2'),")
            .append("b3=document.getElementById('b3');")
            .append("b1.style.background=mix(+h.value,+s.value*.95,+v.value*.5);")
            .append("b2.style.background=mix((+h.value+34)%360,+s.value*.8,+v.value*.4);")
            .append("b3.style.background=mix((+h.value+326)%360,+s.value*.7,+v.value*.32);")
            .append("a.style.background='linear-gradient(90deg,")
            .append(Tone.hex(Tone.surface())).append(",").append(Tone.hex(Tone.containerHigh()))
            .append(")';")
            .append("var r=+s.value/100,e=+g.value/100;")
            .append("function lerp(x,y){return x+(y-x)*e}")
            .append("var floor=mix(+h.value,100*lerp(Math.min(.30,r*.4),Math.min(.80,.30+r*.6)),")
            .append("100*lerp(.035,.19));")
            .append("var deep=mix(+h.value,100*Math.min(.80,.30+r*.6),48);")
            .append("document.body.style.background=floor;")
            .append("var veil=document.getElementById('veil');if(veil){")
            .append("veil.style.background='linear-gradient(180deg,transparent 0%,'+floor+' 92%)'}")
            .append("g.style.background='linear-gradient(90deg,")
            .append("#090909,'+deep+')';")
            .append("var ink=(+v.value>70&&+s.value<80)?'#120D00':'#F6F4F0';")
            .append("var g=document.querySelector('a.go');")
            .append("if(g){g.style.background=c;g.style.color=ink}}")
            .append("z.style.background='linear-gradient(90deg,")
            .append(Tone.hex(Tone.surface())).append(",")
            .append(Tone.hex(Tone.containerHigh())).append(")';")
            .append("function size(){document.getElementById('sample').style.fontSize=")
            .append("(16*z.value/100)+'px'}z.oninput=size;size();")
            .append("w.style.background='linear-gradient(90deg,")
            .append(Tone.hex(Tone.container())).append(",")
            .append(Tone.hex(Tone.primary())).append(")';")
            .append("function keep(){location.href='nixie:look?h='+h.value+'&s='+s.value")
            .append("+'&v='+v.value+'&a='+a.value+'&g='+g.value+'&z='+z.value+'&w='+w.value}")
            .append("h.onchange=s.onchange=v.onchange=a.onchange=g.onchange=z.onchange=")
            .append("w.onchange=keep;")
            .append("h.oninput=s.oninput=v.oninput=a.oninput=g.oninput=paint;paint();")
            .append("</script></body></html>");
        return b.toString();
    }

    private static String keys() {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < Words.IDS.length; i++) {
            if (i > 0) {
                b.append(',');
            }
            b.append('\'').append("w_").append(Words.IDS[i]).append('\'');
        }
        return b.append(']').toString();
    }
}
