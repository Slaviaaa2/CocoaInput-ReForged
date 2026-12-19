// Run with XMODIFIERS=@im=fcitx on an isolated X server with Fcitx 5.
#include "../libcocoainput/x11/libx11cocoainput.h"
#include <X11/extensions/XTest.h>
#include <locale.h>
#include <assert.h>
#include <unistd.h>
static int draws;
static void draw(int c,int f,int n,short len,int wide,char *s,wchar_t *ws,int a,int b,int d) {
    draws++;
}
static void done(void) {}
static void trace(const char *s) { puts(s); }
static void key(Display *display, KeySym sym, int down) {
    XTestFakeKeyEvent(display, XKeysymToKeycode(display, sym), down, 0);
}
static void pump(Display *display, XIC ic) {
    for (int i=0; i<12; i++) {
        XSync(display, False);
        while (XPending(display)) {
            XEvent event;
            XNextEvent(display, &event);
            if (!XFilterEvent(&event, None) && event.type == KeyPress) {
                char buf[128];
                Status status;
                Xutf8LookupString(ic, &event.xkey, buf, sizeof buf, NULL, &status);
            }
        }
        usleep(2000);
    }
}
int main(void) {
    setlocale(LC_ALL, "");
    XSetLocaleModifiers("");
    Display *display = XOpenDisplay(NULL);
    assert(display);
    Window w = XCreateSimpleWindow(display, DefaultRootWindow(display), 10,10,180,100,0,0,0);
    XSelectInput(display,w,KeyPressMask|KeyReleaseMask|FocusChangeMask);
    XMapRaised(display,w);
    XSync(display,False);
    usleep(150000);
    XSetInputFocus(display,w,RevertToParent,CurrentTime);
    XIM im = XOpenIM(display,NULL,NULL,NULL);
    assert(im);
    _GLFWwindowX11 window = { .handle=w };
    window.ic = XCreateIC(im,XNInputStyle,XIMPreeditNothing|XIMStatusNothing,XNClientWindow,w,NULL);
    assert(window.ic);
    assert(initialize((long)&window,w,draw,done,trace,trace,trace));
    for (int i=0;i<20;i++) {
        set_cursor_position(20,30);
        set_focus(1);
        key(display,XK_Control_L,1);
        key(display,XK_Shift_L,1);
        key(display,XK_u,1);
        key(display,XK_u,0);
        key(display,XK_Shift_L,0);
        key(display,XK_Control_L,0);
        key(display,XK_3,1);
        key(display,XK_3,0);
        pump(display,window.ic);
        set_focus(0);
        pump(display,window.ic);
    }
    printf("20 focus cycles, %d preedit callbacks\n",draws);
    return draws == 0;
}
