#include "libwincocoainput.h"
#include <imm.h>
#include <stdlib.h>

static void (*javaDone)(wchar_t*);
static void (*javaDraw)(wchar_t*, int, int);
static int (*javaRect)(float*);

static HWND hwnd;
static HIMC himc;
static WNDPROC glfwWndProc;

static void setCallback(void (*c_draw)(wchar_t*, int, int), void (*c_done)(wchar_t*), int (*c_rect)(float*)) {
	javaDraw = c_draw;
	javaDone = c_done;
	javaRect = c_rect;
}

static LRESULT compositionLocationNotify(HWND hWnd) {
	if (!javaRect) return FALSE;
	float rect[4] = {0, 0, 0, 0};
	CIDebug("ready call javaRect");
	if (javaRect(rect)) {
		return FALSE;
	}
	HIMC imc = ImmGetContext(hWnd);
	if (!imc) return FALSE;
	LONG x = (LONG)rect[0];
	LONG y = (LONG)rect[1];
	LONG w = (LONG)(rect[2] > 0 ? rect[2] : 1);
	LONG h = (LONG)(rect[3] > 0 ? rect[3] : 16);
	COMPOSITIONFORM compForm;
	ZeroMemory(&compForm, sizeof(compForm));
	compForm.dwStyle = CFS_POINT;
	compForm.ptCurrentPos.x = x;
	compForm.ptCurrentPos.y = y;
	ImmSetCompositionWindow(imc, &compForm);

	CANDIDATEFORM candForm;
	ZeroMemory(&candForm, sizeof(candForm));
	candForm.dwIndex = 0;
	candForm.dwStyle = CFS_EXCLUDE;
	candForm.ptCurrentPos.x = x;
	candForm.ptCurrentPos.y = y;
	candForm.rcArea.left = x;
	candForm.rcArea.top = y;
	candForm.rcArea.right = x + w;
	candForm.rcArea.bottom = y + h;
	ImmSetCandidateWindow(imc, &candForm);

	ImmReleaseContext(hWnd, imc);
	return TRUE;
}

static void handleResultString(HWND hWnd, HIMC imc) {
	LONG textSize = ImmGetCompositionStringW(imc, GCS_RESULTSTR, NULL, 0);
	if (textSize <= 0) return;
	size_t count = (size_t)textSize / sizeof(WCHAR);
	LPWSTR buffer = (LPWSTR)calloc(count + 1, sizeof(WCHAR));
	if (!buffer) return;
	LONG copied = ImmGetCompositionStringW(imc, GCS_RESULTSTR, buffer, (DWORD)textSize);
	if (copied > 0 && javaDone) {
		size_t end = (size_t)copied / sizeof(WCHAR);
		if (end > count) end = count;
		buffer[end] = L'\0';
		javaDone(buffer);
	}
	free(buffer);
}

static void handleCompString(HWND hWnd, HIMC imc, LPARAM lParam) {
	LONG cursor = 0;
	if (lParam & GCS_CURSORPOS) {
		LONG c = ImmGetCompositionStringW(imc, GCS_CURSORPOS, NULL, 0);
		if (c >= 0) cursor = c;
	}
	LONG textSize = ImmGetCompositionStringW(imc, GCS_COMPSTR, NULL, 0);
	if (textSize <= 0) {
		if (javaDraw) javaDraw(L"", 0, 0);
		return;
	}
	LONG attrSize = ImmGetCompositionStringW(imc, GCS_COMPATTR, NULL, 0);
	size_t count = (size_t)textSize / sizeof(WCHAR);
	LPWSTR buffer = (LPWSTR)calloc(count + 1, sizeof(WCHAR));
	if (!buffer) return;
	LONG copied = ImmGetCompositionStringW(imc, GCS_COMPSTR, buffer, (DWORD)textSize);
	if (copied <= 0) {
		free(buffer);
		if (javaDraw) javaDraw(L"", 0, 0);
		return;
	}
	size_t end = (size_t)copied / sizeof(WCHAR);
	if (end > count) end = count;
	buffer[end] = L'\0';

	int selected_begin = -1;
	int selected_length = 0;
	if (attrSize > 0) {
		LPBYTE attributes = (LPBYTE)calloc((size_t)attrSize, 1);
		if (attributes) {
			LONG attrCopied = ImmGetCompositionStringW(imc, GCS_COMPATTR, attributes, (DWORD)attrSize);
			if (attrCopied > 0) {
				for (LONG i = 0; i < attrCopied; i++) {
					if (attributes[i] == ATTR_TARGET_CONVERTED) {
						if (selected_begin == -1) {
							selected_begin = (int)i;
						}
						selected_length++;
					}
				}
			}
			free(attributes);
		}
	}
	if (selected_begin >= 0) {
		cursor = selected_begin;
	}
	compositionLocationNotify(hWnd);
	if (javaDraw) javaDraw(buffer, (int)cursor, selected_length);
	free(buffer);
}

static LRESULT CALLBACK wrapper_wndProc(HWND hWnd, UINT msg, WPARAM wParam, LPARAM lParam) {
	switch (msg) {
		case WM_IME_SETCONTEXT: {
			// Hide duplicate system composition window; let candidate UI and TSF work normally.
			lParam &= ~(LPARAM)ISC_SHOWUICOMPOSITIONWINDOW;
			return CallWindowProcW(glfwWndProc, hWnd, msg, wParam, lParam);
		}
		case WM_IME_NOTIFY: {
			if (wParam == IMN_OPENCANDIDATE || wParam == IMN_CHANGECANDIDATE) {
				compositionLocationNotify(hWnd);
			}
			return CallWindowProcW(glfwWndProc, hWnd, msg, wParam, lParam);
		}
		case WM_IME_STARTCOMPOSITION: {
			compositionLocationNotify(hWnd);
			return 0;
		}
		case WM_IME_ENDCOMPOSITION: {
			if (javaDraw) javaDraw(L"", 0, 0);
			return DefWindowProcW(hWnd, msg, wParam, lParam);
		}
		case WM_IME_COMPOSITION: {
			HIMC imc = ImmGetContext(hWnd);
			if (imc) {
				// Always commit result before rendering any new composition string (Meltype live conversion sends both).
				if (lParam & GCS_RESULTSTR) {
					CIDebug("ResultStr");
					handleResultString(hWnd, imc);
				}
				if (lParam & GCS_COMPSTR) {
					handleCompString(hWnd, imc, lParam);
				}
				ImmReleaseContext(hWnd, imc);
			}
			return 0;
		}
		default:
			break;
	}
	return CallWindowProcW(glfwWndProc, hWnd, msg, wParam, lParam);
}

void initialize(
	HWND hwndp,
	void (*c_draw)(wchar_t*, int, int),
	void (*c_done)(wchar_t*),
	int (*c_rect)(float*),
	LogFunction log,
	LogFunction error,
	LogFunction debug
) {
	initLogPointer(log, error, debug);
	CILog("CocoaInput Windows native bridge initialized");
	setCallback(c_draw, c_done, c_rect);
	hwnd = hwndp;
	glfwWndProc = (WNDPROC)GetWindowLongPtrW(hwnd, GWLP_WNDPROC);
	SetWindowLongPtrW(hwnd, GWLP_WNDPROC, (LONG_PTR)wrapper_wndProc);
	CILog("Window procedure replaced");
	himc = ImmGetContext(hwnd);
	if (!himc) {
		himc = ImmCreateContext();
	} else {
		ImmReleaseContext(hwnd, himc);
	}
	HIMC prev = ImmAssociateContext(hwnd, NULL);
	if (prev != NULL) {
		himc = prev;
	}
	CILog("CocoaInput Windows initializer done!");
}

void set_focus(int flag) {
	CIDebug("setFocused:%d", flag);
	if (!hwnd) return;
	if (flag) {
		if (himc != NULL) {
			ImmAssociateContext(hwnd, himc);
		}
		compositionLocationNotify(hwnd);
	} else {
		HIMC cur = ImmGetContext(hwnd);
		if (cur != NULL) {
			ImmNotifyIME(cur, NI_COMPOSITIONSTR, CPS_CANCEL, 0);
			ImmReleaseContext(hwnd, cur);
		}
		HIMC prev = ImmAssociateContext(hwnd, NULL);
		if (prev != NULL) {
			himc = prev;
		}
	}
}
