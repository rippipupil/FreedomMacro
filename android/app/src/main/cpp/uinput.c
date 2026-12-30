// Teclado y ratón virtuales mediante /dev/uinput. Java no puede hacer estos ioctl, por eso va en C.
#include <errno.h>
#include <fcntl.h>
#include <jni.h>
#include <linux/uinput.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/time.h>
#include <unistd.h>

static int emit(int fd, int type, int code, int value) {
    struct input_event ev;
    memset(&ev, 0, sizeof ev);
    ev.type = (unsigned short) type;
    ev.code = (unsigned short) code;
    ev.value = value;
    return write(fd, &ev, sizeof ev) == (ssize_t) sizeof ev ? 0 : -errno;
}

// Devuelve el descriptor abierto, o -errno.
JNIEXPORT jint JNICALL
Java_app_freedommacro_helper_UinputBackend_nativeOpen(JNIEnv *env, jclass cls, jstring jname, jintArray jkeys) {
    (void) cls;
    int fd = open("/dev/uinput", O_WRONLY | O_NONBLOCK | O_CLOEXEC);
    if (fd < 0) return -errno;

    int ok = ioctl(fd, UI_SET_EVBIT, EV_KEY) >= 0 && ioctl(fd, UI_SET_EVBIT, EV_REL) >= 0;
    jsize n = (*env)->GetArrayLength(env, jkeys);
    jint *keys = (*env)->GetIntArrayElements(env, jkeys, NULL);
    if (keys == NULL) { close(fd); return -ENOMEM; }
    for (jsize i = 0; i < n && ok; i++) ok = ioctl(fd, UI_SET_KEYBIT, keys[i]) >= 0;
    (*env)->ReleaseIntArrayElements(env, jkeys, keys, JNI_ABORT);
    ok = ok && ioctl(fd, UI_SET_KEYBIT, BTN_LEFT) >= 0 && ioctl(fd, UI_SET_KEYBIT, BTN_RIGHT) >= 0
            && ioctl(fd, UI_SET_KEYBIT, BTN_MIDDLE) >= 0 && ioctl(fd, UI_SET_RELBIT, REL_X) >= 0
            && ioctl(fd, UI_SET_RELBIT, REL_Y) >= 0 && ioctl(fd, UI_SET_RELBIT, REL_WHEEL) >= 0;

    if (ok) {
        // Forma clásica (uinput_user_dev): funciona también en núcleos antiguos, sin UI_DEV_SETUP.
        struct uinput_user_dev dev;
        memset(&dev, 0, sizeof dev);
        const char *name = (*env)->GetStringUTFChars(env, jname, NULL);
        if (name != NULL) {
            strncpy(dev.name, name, UINPUT_MAX_NAME_SIZE - 1);
            (*env)->ReleaseStringUTFChars(env, jname, name);
        }
        dev.id.bustype = BUS_VIRTUAL;
        dev.id.version = 1;
        ok = write(fd, &dev, sizeof dev) == (ssize_t) sizeof dev && ioctl(fd, UI_DEV_CREATE) >= 0;
    }
    if (!ok) { int e = errno; close(fd); return e ? -e : -EIO; }
    return fd;
}

JNIEXPORT jint JNICALL
Java_app_freedommacro_helper_UinputBackend_nativeEmit(JNIEnv *env, jclass cls, jint fd, jint type, jint code, jint value) {
    (void) env; (void) cls;
    int r = emit(fd, type, code, value);
    return r < 0 ? r : emit(fd, EV_SYN, SYN_REPORT, 0);
}

JNIEXPORT void JNICALL
Java_app_freedommacro_helper_UinputBackend_nativeClose(JNIEnv *env, jclass cls, jint fd) {
    (void) env; (void) cls;
    ioctl(fd, UI_DEV_DESTROY);
    close(fd);
}
