#ifndef EGO_VOICE_H
#define EGO_VOICE_H

#ifdef __cplusplus
extern "C" {
#endif

/* Call exclusively from the same serial worker, including ego_unload.
   Supply the directory containing listen.onnx, clear.onnx, warm.onnx and
   optionally words.bin. Audio is mono PCM at 16 kHz. The caller frees each
   non-null result with free(). An empty transcription means no speech. */
char *ego_listen(const char *modelRoot, const short *pcm, int n);
short *ego_speak(const char *modelRoot, const char *text,
                 int warm, int percent, int *samples);
void ego_unload(void);

#ifdef __cplusplus
}
#endif
#endif
