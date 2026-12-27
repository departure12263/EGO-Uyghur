#ifndef EGO_WAKE_H
#define EGO_WAKE_H
#ifdef __cplusplus
extern "C" {
#endif
/* Test a single voiced segment (16 kHz, signed mono PCM). path identifies the
   bundled ego.bin template file. Sensitivity 0=low, 1=normal, 2=high.
   Fail closed for invalid input, noise, and missing or malformed templates. */
int ego_wake(const short *pcm, int n, const char *path, int sensitivity);
#ifdef __cplusplus
}
#endif
#endif
