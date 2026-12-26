#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <cstdint>
#include <vector>
#include <string>
#include <mutex>
#include <cstring>
#include <sys/stat.h>
#include <fstream>
#include <array>
#include <algorithm>

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "RetroEmuCore", __VA_ARGS__)
using EnvFn = bool(*)(unsigned, void*);
using VideoFn = void(*)(const void*, unsigned, unsigned, size_t);
using AudioFn = void(*)(int16_t, int16_t);
using AudioBatchFn = size_t(*)(const int16_t*, size_t);
using InputPollFn = void(*)();
using InputStateFn = int16_t(*)(unsigned, unsigned, unsigned, unsigned);

struct GameInfo { const char* path; const void* data; size_t size; const char* meta; };
struct SystemInfo { const char* name; const char* version; const char* extensions; bool need_fullpath; bool block_extract; };
struct AvInfo { unsigned base_w, base_h, max_w, max_h; float aspect; double fps, sample_rate; };
struct Session {
    void* library = nullptr;
    void (*init)() = nullptr; void (*deinit)() = nullptr;
    void (*load_game_unload)() = nullptr;
    bool (*load_game)(const GameInfo*) = nullptr;
    void (*get_system_info)(SystemInfo*) = nullptr;
    void (*run)() = nullptr;
    void (*set_env)(EnvFn) = nullptr; void (*set_video)(VideoFn) = nullptr;
    void (*set_audio)(AudioFn) = nullptr; void (*set_audio_batch)(AudioBatchFn) = nullptr;
    void (*set_input_poll)(InputPollFn) = nullptr; void (*set_input_state)(InputStateFn) = nullptr;
    void (*set_controller_port_device)(unsigned, unsigned) = nullptr;
    void (*get_av_info)(AvInfo*) = nullptr;
    std::vector<uint32_t> pixels; unsigned width=0, height=0;
    // Libretro exige 0RGB1555 como formato inicial hasta recibir SET_PIXEL_FORMAT.
    unsigned pixelFormat=0; bool game=false;
};
static std::mutex gMutex;
static Session* gSession = nullptr;
static std::string gSystemDir, gSaveDir, gAssetsDir;
static std::array<bool, 16> gButtons{};
static std::mutex gAudioMutex;
static std::vector<int16_t> gAudioQueue;
static constexpr size_t MAX_AUDIO_SAMPLES = 48000u * 2u * 2u;
static bool environment(unsigned cmd, void* data) {
    switch (cmd) {
        case 3:
            if (data) *static_cast<bool*>(data) = false;
            return true;
        case 7: return true;
        case 9:
            if (data) *static_cast<const char**>(data) = gSystemDir.c_str();
            return true;
        case 10:
            if (!gSession || !data) return false;
            gSession->pixelFormat = *static_cast<unsigned*>(data);
            return gSession->pixelFormat <= 2;
        case 18: return true;
        case 30:
            if (data) *static_cast<const char**>(data) = gAssetsDir.c_str();
            return true;
        case 31:
            if (data) *static_cast<const char**>(data) = gSaveDir.c_str();
            return true;
        default: return false;
    }
}
static void video(const void* data, unsigned w, unsigned h, size_t pitch) {
    std::lock_guard<std::mutex> lock(gMutex);
    if (!gSession || !data || data == reinterpret_cast<const void*>(-1) || !w || !h || w > 4096 || h > 4096) return;
    const size_t bytesPerPixel = gSession->pixelFormat == 1 ? 4u : 2u;
    if (pitch < static_cast<size_t>(w) * bytesPerPixel) return;
    gSession->width=w; gSession->height=h; gSession->pixels.resize((size_t)w*h);
    const auto* src=(const uint8_t*)data;
    for (unsigned y=0;y<h;y++) {
        if (gSession->pixelFormat == 1) {
            // Libretro XRGB8888 no garantiza alpha. Android Bitmap ARGB_8888
            // interpreta alpha=0 como totalmente transparente: fuerza alpha opaco.
            const auto* row = reinterpret_cast<const uint32_t*>(src + y * pitch);
            for (unsigned x = 0; x < w; ++x) {
                gSession->pixels[(size_t)y * w + x] = row[x] | 0xff000000u;
            }
        } else {
            const auto* row=reinterpret_cast<const uint16_t*>(src+y*pitch);
            for (unsigned x=0;x<w;x++) {
                uint16_t px=row[x]; unsigned r,g,b;
                if (gSession->pixelFormat == 0) {
                    r=((px>>10)&31)*255/31; g=((px>>5)&31)*255/31; b=(px&31)*255/31;
                } else {
                    r=((px>>11)&31)*255/31; g=((px>>5)&63)*255/63; b=(px&31)*255/31;
                }
                gSession->pixels[(size_t)y*w+x]=0xff000000u|(r<<16)|(g<<8)|b;
            }
        }
    }
}
static void audio(int16_t left, int16_t right) {
    std::lock_guard<std::mutex> lock(gAudioMutex);
    if (gAudioQueue.size() + 2 > MAX_AUDIO_SAMPLES) gAudioQueue.erase(gAudioQueue.begin(), gAudioQueue.begin() + 2);
    gAudioQueue.push_back(left); gAudioQueue.push_back(right);
}
static size_t audioBatch(const int16_t* samples, size_t frames) {
    if (!samples || !frames) return 0;
    std::lock_guard<std::mutex> lock(gAudioMutex);
    const size_t count = frames * 2;
    if (count >= MAX_AUDIO_SAMPLES) {
        gAudioQueue.assign(samples + count - MAX_AUDIO_SAMPLES, samples + count);
        return frames;
    }
    if (gAudioQueue.size() + count > MAX_AUDIO_SAMPLES) {
        const size_t remove = gAudioQueue.size() + count - MAX_AUDIO_SAMPLES;
        gAudioQueue.erase(gAudioQueue.begin(), gAudioQueue.begin() + ((remove + 1u) / 2u) * 2u);
    }
    gAudioQueue.insert(gAudioQueue.end(), samples, samples + count);
    return frames;
}
static void inputPoll() {}
static int16_t inputState(unsigned port, unsigned device, unsigned index, unsigned id) {
    if (port != 0 || device != 1 || index != 0 || id >= gButtons.size()) return 0;
    return gButtons[id] ? 1 : 0;
}

template<typename T> static T sym(void* h, const char* n) { return reinterpret_cast<T>(dlsym(h,n)); }

extern "C" JNIEXPORT jlong JNICALL
Java_com_retroemu_core_LibretroBridge_nativeCreate(JNIEnv*, jobject) {
    return reinterpret_cast<jlong>(new Session());
}
extern "C" JNIEXPORT jboolean JNICALL
Java_com_retroemu_core_LibretroBridge_nativeLoadCore(JNIEnv* env, jobject, jlong handle, jstring path) {
    auto* s=reinterpret_cast<Session*>(handle); if (!s || !path) return JNI_FALSE;
    const char* p=env->GetStringUTFChars(path,nullptr);
    std::string corePath(p);
    size_t slash=corePath.find_last_of('/');
    std::string coreDir=slash==std::string::npos ? "." : corePath.substr(0,slash);
    size_t parent=coreDir.find_last_of('/');
    std::string filesDir=parent==std::string::npos ? coreDir : coreDir.substr(0,parent);
    gSystemDir=filesDir+"/system"; gSaveDir=filesDir+"/saves"; gAssetsDir=filesDir+"/assets";
    mkdir(gSystemDir.c_str(),0700); mkdir(gSaveDir.c_str(),0700); mkdir(gAssetsDir.c_str(),0700);
    s->library=dlopen(p,RTLD_NOW|RTLD_LOCAL); env->ReleaseStringUTFChars(path,p);
    if (!s->library) { LOGE("dlopen: %s",dlerror()); return JNI_FALSE; }
    s->init=sym<decltype(s->init)>(s->library,"retro_init");
    s->deinit=sym<decltype(s->deinit)>(s->library,"retro_deinit");
    s->load_game=sym<decltype(s->load_game)>(s->library,"retro_load_game");
    s->get_system_info=sym<decltype(s->get_system_info)>(s->library,"retro_get_system_info");
    s->load_game_unload=sym<decltype(s->load_game_unload)>(s->library,"retro_unload_game");
    s->run=sym<decltype(s->run)>(s->library,"retro_run");
    s->set_env=sym<decltype(s->set_env)>(s->library,"retro_set_environment");
    s->set_video=sym<decltype(s->set_video)>(s->library,"retro_set_video_refresh");
    s->set_audio=sym<decltype(s->set_audio)>(s->library,"retro_set_audio_sample");
    s->set_audio_batch=sym<decltype(s->set_audio_batch)>(s->library,"retro_set_audio_sample_batch");
    s->set_input_poll=sym<decltype(s->set_input_poll)>(s->library,"retro_set_input_poll");
    s->set_input_state=sym<decltype(s->set_input_state)>(s->library,"retro_set_input_state");
    s->set_controller_port_device=sym<decltype(s->set_controller_port_device)>(s->library,"retro_set_controller_port_device");
    s->get_av_info=sym<decltype(s->get_av_info)>(s->library,"retro_get_system_av_info");
    if (!s->init || !s->deinit || !s->load_game || !s->get_system_info || !s->run ||
        !s->set_env || !s->set_video || !s->load_game_unload) {
        LOGE("El núcleo no exporta todos los símbolos Libretro obligatorios");
        dlclose(s->library); s->library=nullptr;
        return JNI_FALSE;
    }
    { std::lock_guard<std::mutex> lock(gMutex); gSession=s; }
    s->set_env(environment); s->set_video(video);
    if (s->set_audio) s->set_audio(audio);
    if (s->set_audio_batch) s->set_audio_batch(audioBatch);
    if (s->set_input_poll) s->set_input_poll(inputPoll);
    if (s->set_input_state) s->set_input_state(inputState);
    if (s->set_controller_port_device) s->set_controller_port_device(0, 1);
    { std::lock_guard<std::mutex> lock(gAudioMutex); gAudioQueue.clear(); }
    s->init(); return JNI_TRUE;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_com_retroemu_core_LibretroBridge_nativeLoadGame(JNIEnv* env, jobject, jlong handle, jstring path) {
    auto* s=reinterpret_cast<Session*>(handle); if (!s || !s->load_game || !path) return JNI_FALSE;
    const char* p=env->GetStringUTFChars(path,nullptr);
    SystemInfo system{}; s->get_system_info(&system);
    std::vector<uint8_t> content;
    const void* data=nullptr; size_t size=0;
    if (!system.need_fullpath) {
        std::ifstream input(p,std::ios::binary);
        if (!input) { env->ReleaseStringUTFChars(path,p); return JNI_FALSE; }
        content.assign(std::istreambuf_iterator<char>(input),std::istreambuf_iterator<char>());
        data=content.data(); size=content.size();
        if (content.empty()) { env->ReleaseStringUTFChars(path,p); return JNI_FALSE; }
    }
    GameInfo info{p,data,size,nullptr}; bool ok=s->load_game(&info);
    env->ReleaseStringUTFChars(path,p); s->game=ok;
    if (ok && s->set_controller_port_device) s->set_controller_port_device(0, 1);
    return ok?JNI_TRUE:JNI_FALSE;
}
extern "C" JNIEXPORT void JNICALL
Java_com_retroemu_core_LibretroBridge_nativeRunFrame(JNIEnv*, jobject, jlong handle) {
    auto* s=reinterpret_cast<Session*>(handle); if (s && s->game && s->run) s->run();
}
extern "C" JNIEXPORT jintArray JNICALL
Java_com_retroemu_core_LibretroBridge_nativeGetFrame(JNIEnv* env, jobject, jlong handle) {
    auto* s=reinterpret_cast<Session*>(handle); if (!s) return nullptr;
    std::lock_guard<std::mutex> lock(gMutex);
    if (s->pixels.empty()) return nullptr;
    jintArray result=env->NewIntArray((jsize)s->pixels.size());
    env->SetIntArrayRegion(result,0,(jsize)s->pixels.size(),reinterpret_cast<const jint*>(s->pixels.data()));
    return result;
}
extern "C" JNIEXPORT jintArray JNICALL
Java_com_retroemu_core_LibretroBridge_nativeGetFrameSize(JNIEnv* env, jobject, jlong handle) {
    auto* s=reinterpret_cast<Session*>(handle); jint values[2]={s?(jint)s->width:0,s?(jint)s->height:0};
    jintArray result=env->NewIntArray(2); env->SetIntArrayRegion(result,0,2,values); return result;
}
extern "C" JNIEXPORT void JNICALL
Java_com_retroemu_core_LibretroBridge_nativeSetButton(JNIEnv*, jobject, jlong handle, jint button, jboolean pressed) {
    if (handle && button >= 0 && button < static_cast<jint>(gButtons.size())) {
        gButtons[static_cast<size_t>(button)] = pressed == JNI_TRUE;
    }
}
extern "C" JNIEXPORT void JNICALL
Java_com_retroemu_core_LibretroBridge_nativeDestroy(JNIEnv*, jobject, jlong handle) {
    auto* s=reinterpret_cast<Session*>(handle); if (!s) return;
    { std::lock_guard<std::mutex> lock(gMutex); if (gSession==s) gSession=nullptr; }
    if (s->game && s->load_game_unload) s->load_game_unload();
    if (s->deinit) s->deinit();
    if (s->library) dlclose(s->library);
    delete s;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_retroemu_core_LibretroBridge_nativeGetAudioSampleRate(JNIEnv*, jobject, jlong handle) {
    auto* s = reinterpret_cast<Session*>(handle);
    if (!s || !s->get_av_info) return 48000;
    AvInfo info{};
    s->get_av_info(&info);
    if (info.sample_rate < 8000.0 || info.sample_rate > 192000.0) return 48000;
    return static_cast<jint>(info.sample_rate + 0.5);
}
extern "C" JNIEXPORT jshortArray JNICALL
Java_com_retroemu_core_LibretroBridge_nativeGetAudio(JNIEnv* env, jobject, jlong, jint maxSamples) {
    if (maxSamples <= 0) return nullptr;
    std::lock_guard<std::mutex> lock(gAudioMutex);
    size_t count = std::min(static_cast<size_t>(maxSamples), gAudioQueue.size());
    count &= ~static_cast<size_t>(1);
    if (!count) return nullptr;
    jshortArray result = env->NewShortArray(static_cast<jsize>(count));
    if (!result) return nullptr;
    env->SetShortArrayRegion(result, 0, static_cast<jsize>(count), reinterpret_cast<const jshort*>(gAudioQueue.data()));
    gAudioQueue.erase(gAudioQueue.begin(), gAudioQueue.begin() + count);
    return result;
}
