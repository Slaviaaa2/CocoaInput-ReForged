#include <windows.h>
#include <stdio.h>

#include "logger.h"

#ifdef _WIN32
#define CI_EXPORT __declspec(dllexport)
#else
#define CI_EXPORT
#endif

CI_EXPORT void initialize(
	HWND hwnd,
	void (*c_draw)(wchar_t*, int, int),
	void (*c_done)(wchar_t*),
	int (*c_rect)(float*),
	LogFunction log,
	LogFunction error,
	LogFunction debug
);

CI_EXPORT void set_focus(int flag);
