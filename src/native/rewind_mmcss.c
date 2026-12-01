#include <stdint.h>
#include <windows.h>
#include <jni.h>

/* Explicit Windows ABI also works with JNI headers from the build host. */
typedef HANDLE (WINAPI *SetThreadTask)(LPCWSTR, LPDWORD);
typedef BOOL (WINAPI *RevertThreadTask)(HANDLE);

struct Registration {
    HMODULE library;
    HANDLE task;
    RevertThreadTask revert;
};

__declspec(dllexport) jlong WINAPI Java_net_minecraft_rewind_nativewin_GameThreadScheduling_registerCurrentThread(
    JNIEnv *env, jclass type) {
    (void)env;
    (void)type;
    HMODULE library = LoadLibraryExW(L"avrt.dll", NULL, LOAD_LIBRARY_SEARCH_SYSTEM32);
    if (library == NULL) {
        return 0;
    }

    SetThreadTask set = (SetThreadTask)GetProcAddress(library, "AvSetMmThreadCharacteristicsW");
    RevertThreadTask revert = (RevertThreadTask)GetProcAddress(library, "AvRevertMmThreadCharacteristics");
    if (set == NULL || revert == NULL) {
        FreeLibrary(library);
        return 0;
    }

    HANDLE heap = GetProcessHeap();
    struct Registration *registration = HeapAlloc(heap, 0, sizeof(*registration));
    if (registration == NULL) {
        FreeLibrary(library);
        return 0;
    }

    DWORD taskIndex = 0;
    HANDLE task = set(L"Games", &taskIndex);
    if (task == NULL) {
        HeapFree(heap, 0, registration);
        FreeLibrary(library);
        return 0;
    }

    registration->library = library;
    registration->task = task;
    registration->revert = revert;
    return (jlong)(intptr_t)registration;
}

__declspec(dllexport) jboolean WINAPI Java_net_minecraft_rewind_nativewin_GameThreadScheduling_revertCurrentThread(
    JNIEnv *env, jclass type, jlong handle) {
    (void)env;
    (void)type;
    struct Registration *registration = (struct Registration *)(intptr_t)handle;
    BOOL reverted = registration->revert(registration->task);
    FreeLibrary(registration->library);
    HeapFree(GetProcessHeap(), 0, registration);
    return reverted ? JNI_TRUE : JNI_FALSE;
}
