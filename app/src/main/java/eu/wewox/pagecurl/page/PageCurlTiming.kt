package eu.wewox.pagecurl.page

/**
 * 白い熊 百万瞬間: how long a page takes to fall over once the finger has let go of it, in
 * milliseconds. Upstream uses the default spring, which is over in a moment.
 */
public object PageCurlTiming {
    @Volatile
    public var turnMillis: Int = 800
}
