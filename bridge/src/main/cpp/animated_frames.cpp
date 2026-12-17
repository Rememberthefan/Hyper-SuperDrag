// SPDX-License-Identifier: GPL-3.0-only
#include <jni.h>
#include <android/bitmap.h>
#include <android/imagedecoder.h>
#include <algorithm>
#include <memory>
#include <vector>

// Use the platform codec instead of sampling a running drawable with a timer.
// Keep the previous RGBA canvas intact for ANMF blending and disposal.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_github_leaf_hyperportal_share_WebpFrames_decode(JNIEnv* env, jobject sink, jint fd) {
    AImageDecoder* raw = nullptr;
    if (AImageDecoder_createFromFd(fd, &raw) != ANDROID_IMAGE_DECODER_SUCCESS || !raw) return false;
    std::unique_ptr<AImageDecoder, decltype(&AImageDecoder_delete)> decoder(raw, AImageDecoder_delete);
    if (!AImageDecoder_isAnimated(raw)) return false;
    const auto* header = AImageDecoder_getHeaderInfo(raw);
    const int w = AImageDecoderHeaderInfo_getWidth(header);
    const int h = AImageDecoderHeaderInfo_getHeight(header);
    if (w < 1 || h < 1 || w > 8192 || h > 8192 || int64_t(w)*h > 16000000) return false;
    const int side = std::max(w, h);
    const int tw = side > 320 ? std::max(1, w * 320 / side) : w;
    const int th = side > 320 ? std::max(1, h * 320 / side) : h;
    if (AImageDecoder_setAndroidBitmapFormat(raw, ANDROID_BITMAP_FORMAT_RGBA_8888) != 0 ||
        AImageDecoder_setTargetSize(raw, tw, th) != 0) return false;
    std::unique_ptr<AImageDecoderFrameInfo, decltype(&AImageDecoderFrameInfo_delete)>
        info(AImageDecoderFrameInfo_create(), AImageDecoderFrameInfo_delete);
    if (!info) return false;
    const auto accept = env->GetMethodID(env->GetObjectClass(sink), "accept", "([IIII)V");
    if (!accept) return false;
    try {
        const int count = tw * th;
        std::vector<uint8_t> rgba(count * 4);
        std::vector<jint> output(count);
        for (int frame = 0; frame < 80 && (frame + 1) * count <= 5000000; ++frame) {
            if (AImageDecoder_getFrameInfo(raw, info.get()) != 0 ||
                AImageDecoder_decodeImage(raw, rgba.data(), tw * 4, rgba.size()) != 0) return false;
            const int64_t ms = AImageDecoderFrameInfo_getDuration(info.get()) / 1000000;
            for (int i = 0; i < count; ++i) {
                const auto* p = rgba.data() + i * 4;
                const uint32_t alpha = p[3];
                auto channel = [alpha](uint32_t c) {
                    return alpha == 0 ? 0u : std::min(255u, (c * 255 + alpha / 2) / alpha);
                };
                output[i] = static_cast<jint>((alpha << 24) | (channel(p[0]) << 16) |
                                              (channel(p[1]) << 8) | channel(p[2]));
            }
            auto pixels = env->NewIntArray(count);
            if (!pixels) return false;
            env->SetIntArrayRegion(pixels, 0, count, output.data());
            if (env->ExceptionCheck()) return false;
            env->CallVoidMethod(sink, accept, pixels, tw, th, jint(std::clamp<int64_t>(ms, 20, 10000)));
            env->DeleteLocalRef(pixels);
            if (env->ExceptionCheck()) return false;
            const int rc = AImageDecoder_advanceFrame(raw);
            if (rc == ANDROID_IMAGE_DECODER_FINISHED) return frame >= 1;
            if (rc != ANDROID_IMAGE_DECODER_SUCCESS) return false;
        }
    } catch (...) { return false; }
    // A long animation outside the budget stays in its original format, never truncated.
    return false;
}
