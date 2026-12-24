// Run by tests/restart-x11.sh: Fcitx 5 dies and comes back while the window stays open.
#include "../libcocoainput/x11/libx11cocoainput.h"
#include <X11/extensions/XTest.h>
#include <locale.h>
#include <stdlib.h>
#include <assert.h>
#include <unistd.h>
static int draws;
static void draw(int c,int f,int n,short len,int wide,char *s,wchar_t *ws,int a,int b,int d) {
    draws++;
}
static void done(void) {}
static void trace(const char *s) { puts(s); }
static XIM im;
static _GLFWwindowX11 window;
static void key(Display *display, KeySym sym, int down) {
    XTestFakeKeyEvent(display, XKeysymToKeycode(display, sym), down, 0);
}
static void pump(Display *display) {
    for (int i=0; i<12; i++) {
        XSync(display, False);
        while (XPending(display)) {
            XEvent event;
            XNextEvent(display, &event);
            if (!XFilterEvent(&event, None) && event.type == KeyPress && window.ic) {
                char buf[128];
                Status status;
                Xutf8LookupString(window.ic, &event.xkey, buf, sizeof buf, NULL, &status);
            }
        }
        usleep(2000);
    }
}
// The same three steps as in GLFW's x11_init.c.
static void imDestroyed(XIM gone, XPointer a, XPointer b) { im = NULL; }
static void icDestroyed(XIC gone, XPointer a, XPointer b) { window.ic = NULL; }
static void instantiated(Display *display, XPointer a, XPointer b) {
    static XIMCallback imGone = { NULL, (XIMProc)imDestroyed }, icGone = { NULL, (XIMProc)icDestroyed };
    if (im) return;
    im = XOpenIM(display,NULL,NULL,NULL);
    if (!im) return;
    XSetIMValues(im,XNDestroyCallback,&imGone,NULL);
    window.ic = XCreateIC(im,XNInputStyle,XIMPreeditNothing|XIMStatusNothing,XNClientWindow,window.handle,XNFocusWindow,window.handle,XNDestroyCallback,&icGone,NULL);
}
static int compose(Display *display) {
    int before = draws;
    for (int i=0;i<5;i++) {
        set_cursor_position(20,30);
        set_focus(1);
        key(display,XK_Control_L,1); key(display,XK_Shift_L,1);
        key(display,XK_u,1); key(display,XK_u,0);
        key(display,XK_Shift_L,0); key(display,XK_Control_L,0);
        key(display,XK_3,1); key(display,XK_3,0);
        pump(display);
        set_focus(0);
        pump(display);
    }
    return draws - before;
}
static void hold(Display *display, const char *name) {
    char path[256];
    snprintf(path,sizeof path,"%s/%s",getenv("STEPS"),name);
    fclose(fopen(path,"w"));
    snprintf(path,sizeof path,"%s/%s.done",getenv("STEPS"),name);
    while (access(path,F_OK)) pump(display);
    for (int i=0;i<20;i++) pump(display);
}
int main(void) {
    setvbuf(stdout,NULL,_IONBF,0);
    setlocale(LC_ALL, "");
    XSetLocaleModifiers("");
    Display *display = XOpenDisplay(NULL);
    assert(display);
    window.handle = XCreateSimpleWindow(display, DefaultRootWindow(display), 10,10,180,100,0,0,0);
    XSelectInput(display,window.handle,KeyPressMask|KeyReleaseMask|FocusChangeMask);
    XMapRaised(display,window.handle);
    XSync(display,False);
    usleep(150000);
    XSetInputFocus(display,window.handle,RevertToParent,CurrentTime);
    XRegisterIMInstantiateCallback(display,NULL,NULL,NULL,(XIDProc)instantiated,NULL);
    pump(display);
    assert(window.ic);
    assert(initialize((long)&window,window.handle,draw,done,trace,trace,trace));
    int first = compose(display);
    hold(display,"stop");
    int without = compose(display);
    hold(display,"start");
    int second = compose(display);
    printf("preedit callbacks: %d, without a server %d, after its return %d\n",first,without,second);
    return !(first > 0 && without == 0 && second > 0);
}
