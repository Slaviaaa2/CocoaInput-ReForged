#include "libx11cocoainput.h"
#include <stdlib.h>
#include <string.h>

void (*javaDone)();
void (*javaDraw)(int,int,int,short,int,char*,wchar_t*,int,int,int);
XICCallback calet,start,done,draw;
XICCallback s_start,s_done,s_draw;




void setCallback(void (*c_draw)(int,int,int,short,int,char*,wchar_t*,int,int,int),void(*c_done)()){
	javaDraw=c_draw;
	javaDone=c_done;
}


int preeditCalet(XIC xic,XPointer clientData,XPointer data){
	return 0;
}
int preeditStart(XIC xic,XPointer clientData,XPointer data){
	return -1;
}
int preeditDone(XIC xic,XPointer clientData,XPointer data){
	if (javaDone) javaDone();
	return 0;
}
int preeditDraw(XIC xic,XPointer clientData,XPointer structptr){
	XIMPreeditDrawCallbackStruct* structure=(XIMPreeditDrawCallbackStruct*)structptr;

	int secondary=0;
	int length=0;
	if(structure->text){
		int i=0;
		int secondary_determined=0;
		for(i=0;i!=structure->text->length;i++){
			XIMFeedback fb = structure->text->feedback ? structure->text->feedback[i] : 0;
			int highlighted = (fb & (XIMReverse | XIMHighlight)) != 0;
			if(!secondary_determined && highlighted){
				secondary=i;
				secondary_determined=1;
			}
			if(secondary_determined){
				if(highlighted) length++;
				else break;
			}
		}
	}

	if(structure->text && javaDraw){
		int textLen = structure->text->length > 0 ? structure->text->length : 0;
		if(structure->text->encoding_is_wchar){
			wchar_t* copy = (wchar_t*)calloc((size_t)textLen + 1, sizeof(wchar_t));
			if(copy){
				if(textLen > 0 && structure->text->string.wide_char){
					memcpy(copy, structure->text->string.wide_char, (size_t)textLen * sizeof(wchar_t));
				}
				copy[textLen] = L'\0';
				javaDraw(
					structure->caret,
					structure->chg_first,
					structure->chg_length,
					(short)textLen,
					1,
					"",
					copy,
					0,
					secondary,
					secondary+length
				);
				free(copy);
			}
		} else {
			char* copy = (char*)calloc((size_t)textLen + 1, 1);
			if(copy){
				if(textLen > 0 && structure->text->string.multi_byte){
					memcpy(copy, structure->text->string.multi_byte, (size_t)textLen);
				}
				copy[textLen] = '\0';
				javaDraw(
					structure->caret,
					structure->chg_first,
					structure->chg_length,
					(short)textLen,
					0,
					copy,
					L"",
					0,
					secondary,
					secondary+length
				);
				free(copy);
			}
		}
	}
	else if (javaDraw) {
		javaDraw(
			structure->caret,
			structure->chg_first,
			structure->chg_length,
			0,
			0,
			"",
			L"",
			0,
			0,
			0
		);
	}

	// Never issue nested XIM requests from PreeditDraw.
	return 0;
}

int statusStart(XIC xic,XPointer clientData,XPointer data){
	return 0;
}
int statusDone(XIC xic,XPointer clientData,XPointer data){
	return 0;
}
int statusDraw(XIC xic,XPointer clientData,XPointer data/*,XIMStatusDrawCallbackStruct *structure*/){
	return 0;
}



XVaNestedList preeditCallbacksList(){
	calet.client_data=NULL;
	start.client_data=NULL;
	done.client_data=NULL;
	draw.client_data=NULL;
	calet.callback=preeditCalet;
	start.callback=preeditStart;
	done.callback=preeditDone;
	draw.callback=preeditDraw;
	return XVaCreateNestedList(0,
		XNPreeditStartCallback,
		&start,
		XNPreeditCaretCallback,
		&calet,
		XNPreeditDoneCallback,
		&done,
		XNPreeditDrawCallback,
		&draw,NULL);
}


XVaNestedList statusCallbacksList(){
	s_start.client_data=NULL;
	s_done.client_data=NULL;
	s_draw.client_data=NULL;
	s_start.callback=statusStart;
	s_done.callback=statusDone;
	s_draw.callback=statusDraw;
	return XVaCreateNestedList(0,
		XNStatusStartCallback,
		&s_start,
		XNStatusDoneCallback,
		&s_done,
		XNStatusDrawCallback,
		&s_draw,NULL);
}



_GLFWwindowX11 * x11c; //_GLFWwindowX11のアドレス
XIM xim; //_GLFWwindowX11が保持するXIM
Window xwindow; //
int cursor_x;
int cursor_y;


XIC activeic; // IMが有効なIC
XIC inactiveic; //IMが無効なIC



// The input method server can go away at any time (restarting Fcitx is enough). Xlib then reports every context as
// destroyed, and using one afterwards crashes. GLFW reopens the method when a server returns and stores a new context
// in its window; adopt() builds ours from that one.
static void contextDestroyed(XIC ic, XPointer clientData, XPointer callData){
	if (x11c && (x11c->ic == activeic || x11c->ic == inactiveic)) x11c->ic = NULL;
	if (activeic && javaDone) javaDone(); // whatever was being composed is lost
	activeic = NULL;
	inactiveic = NULL;
	xim = NULL;
}

static XIMCallback destroyed;

// Creates our two contexts from the one GLFW made and puts the inactive one in its place.
static int adopt(){
	XIC ic = x11c->ic;
	xim = XIMOfIC(ic);
	if (!xim) {
		CIError("GLFW did not create an XIM (check XMODIFIERS and Fcitx5)");
		return 0;
	}
	CILog("XIM mem address:%p",xim);
	destroyed.client_data = NULL;
	destroyed.callback = (XIMProc)contextDestroyed;
	XIC plain = XCreateIC(
                xim,
                XNClientWindow,
                xwindow,
                XNFocusWindow,
                xwindow,
                XNInputStyle,
                XIMPreeditNone|XIMStatusNone,
                XNDestroyCallback,
                &destroyed,
                NULL);
	XVaNestedList preedit = preeditCallbacksList();
	XVaNestedList status = statusCallbacksList();
	XIC composing = XCreateIC(
                xim,
                XNClientWindow,
                xwindow,
                XNFocusWindow,
                xwindow,
                XNInputStyle,
                XIMPreeditCallbacks|XIMStatusCallbacks,
                XNPreeditAttributes,
                preedit,
                XNStatusAttributes,
                status,
                XNDestroyCallback,
                &destroyed,
                NULL);
	XFree(preedit);
	XFree(status);
	if (!plain || !composing) {
		CIError("Could not create the XIM input contexts");
		if (composing) XDestroyIC(composing);
		if (plain) XDestroyIC(plain);
		return 0;
	}
	inactiveic = plain;
	activeic = composing;
	XUnsetICFocus(activeic);
	XSetICFocus(inactiveic);
	XDestroyIC(ic);
	x11c->ic = inactiveic;
	CILog("Created activeic:%p inactiveic:%p", activeic, inactiveic);
	return 1;
}

// False while there is no input method to talk to.
static int ready(){
	if (activeic) return 1;
	return x11c && x11c->ic && adopt();
}

int initialize(
	long waddr,
	long xw,
	void (*c_draw)(int,int,int,short,int,char*,wchar_t*,int,int,int),
	void(*c_done)(),
	LogFunction log,
	LogFunction error,
	LogFunction debug
	){
	initLogPointer(log,error,debug);
	CILog("CocoaInput X11 Clang Initializer start. library compiled at  %s %s",__DATE__,__TIME__);

	setCallback(c_draw,c_done);

	CILog("Window ptr:%p",(Window)xw);
	CILog("GLFWwindow ptr:%p",(void*)waddr);
	CILog("Searching _GLFWwindowx11 from GLFWwindow ptr...");
	int i;
	XIC ic=NULL;
	for(i=0;i<0x500;i+=sizeof(void *)){
		Window po = (*(((_GLFWwindowX11*)(waddr+i)))).handle;
                if(po!=xw)continue;
		x11c = (((_GLFWwindowX11*)(waddr+i)));
                ic = (*(((_GLFWwindowX11*)(waddr+i)))).ic;
                CILog("Found offset:%d ,_GLFWwindowX11(%p)=GLFWwindow(%p)+%d ",i,x11c,(void*)waddr,i);
		break;
	}
	if (!xw || !x11c || !ic) {
		CIError("Could not find the GLFW X11 input context");
		return 0;
	}
	CILog("XIC mem address:%p",x11c->ic);
	xwindow=xw;
	if (!adopt()) return 0;
	CILog("CocoaInput X11 initializer done!");
	return 1;
}

void set_focus(int flag){
	if (!ready()) return;
	XIC next = flag ? activeic : inactiveic;
	if (!next || next == x11c->ic) return;
	XUnsetICFocus(x11c->ic);
	x11c->ic = next;
	XSetICFocus(next);
}

void set_cursor_position(int x, int y){
	cursor_x = x;
	cursor_y = y;
	if (!ready()) return;
	XPoint place = { (short)x, (short)y };
	XVaNestedList attr = XVaCreateNestedList(0, XNSpotLocation, &place, NULL);
	if (!attr) return;
	XSetICValues(activeic, XNPreeditAttributes, attr, NULL);
	XFree(attr);
}
