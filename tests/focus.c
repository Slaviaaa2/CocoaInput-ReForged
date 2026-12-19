// Link against the extracted x11/libx11cocoainput.so with -lX11.
// Simulate an XIM server delivering a last empty draw during focus loss.
#include <X11/Xlib.h>
#include <assert.h>
#include <stddef.h>

extern XIC activeic, inactiveic;
extern struct window { Colormap colormap; Window handle, parent; XIC ic; } *x11c;
extern void set_focus(int);
extern int preeditDraw(XIC, XPointer, XPointer);
extern void initLogPointer(void (*)(const char *), void (*)(const char *), void (*)(const char *));
extern void (*javaDraw)(int,int,int,short,int,char*,wchar_t*,int,int,int);
static int draws, exits, entries;
static void quiet(const char *s) {}
static void draw(int caret,int first,int count,short len,int wide,char *s,wchar_t *ws,int a,int b,int c) {
    draws++;
}
char *XSetICValues(XIC ic, ...) {
    assert(0 && "nested request inside PreeditDraw");
    return NULL;
}
void XUnsetICFocus(XIC ic) {
    exits++;
    if (ic == activeic) {
        XIMPreeditDrawCallbackStruct event = { .chg_length = 3 };
        preeditDraw(ic, NULL, (XPointer)&event);
    }
}
void XSetICFocus(XIC ic) { entries++; }

int main(void) {
    static struct window win;
    static int a, b;
    activeic = (XIC)&a;
    inactiveic = (XIC)&b;
    x11c = &win;
    win.ic = inactiveic;
    javaDraw = draw;
    initLogPointer(quiet, quiet, quiet);
    for (int i = 0; i < 10000; i++) {
        set_focus(1);
        set_focus(1);
        assert(win.ic == activeic);
        set_focus(0);
        set_focus(0);
        assert(win.ic == inactiveic);
    }
    assert(draws == 10000 && exits == 20000 && entries == exits);
}
