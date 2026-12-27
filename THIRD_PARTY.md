# 第三方组件和资源

EGO 自有原创内容适用[非商业使用许可](LICENSE)。第三方组件各自的许可只适用于对应材料。

代码仓库包含 Noto 字体、ONNX Runtime 头文件和许可声明。离线资源包单独提供给有权使用这些资源的构建者。各组件沿用各自的许可，项目没有为它们重新授权。上游作者未为 EGO 背书。

| 组件 | 用途与处理 | 来源与许可 |
| --- | --- | --- |
| Clear | 维吾尔语合成，转换为 ONNX | [Meta MMS-TTS](https://huggingface.co/facebook/mms-tts-uig-script_arabic) · [CC BY-NC 4.0](licenses/legalcode.txt) |
| Warm | 维吾尔语合成，基于 MMS-TTS 微调并转换为 ONNX | [ixxan / UQSpeech](https://huggingface.co/ixxan/mms-tts-uig-script_arabic-UQSpeech) · [CC BY-NC 4.0](licenses/legalcode.txt) |
| XLS-R Uyghur CV18 | 维吾尔语识别，INT8 量化和本地 CTC 解码 | [mamatjan](https://huggingface.co/mamatjan/xls-r-uyghur-cv18) 与 [ONNX Community](https://huggingface.co/onnx-community/xls-r-uyghur-cv18-ONNX) · [Apache 2.0](licenses/LICENSE-2.0.txt) |
| ElgekAI 词表 | 从 unigram 词表筛选、规范化、补充并编译为解码词典 | [W2V-BERT-2.0-Uyghur-UAS](https://huggingface.co/ElgekAI/W2V-BERT-2.0-Uyghur-UAS) · [MIT](licenses/ElgekAI-LICENSE) · [声明](licenses/ElgekAI-NOTICE) |
| ONNX Runtime 1.23.2 | Android AAR 中的 Java 和 JNI 库，iOS 真机 ARM64 静态库及 C 头文件 | [Microsoft](https://github.com/microsoft/onnxruntime/tree/v1.23.2) · [MIT](ios/ORT-LICENSE) · [其他声明](ios/ORT-ThirdPartyNotices.txt) |
| Noto Sans Arabic | 两个平台的维文显示字体 | [Noto Project Authors](https://github.com/notofonts/arabic) · [SIL OFL 1.1](licenses/OFL.txt) |

两种语音使用文本规范化、语速和音量处理，部分提示音、闹铃和唤醒样本由语音合成生成。请遵守 [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/) 的署名与非商业条件。仓库未包含原始训练集、模型权重或提示音文件。

天气数据来自 [Open-Meteo](https://open-meteo.com/)（[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)），应用会做舍入、翻译和语音概括。在线问答和可选联网搜索使用 [DeepSeek](https://platform.deepseek.com/)，按用户自己的账号计费。服务限制和条款由服务商制定。

完整的应用内声明可在 [Android](android/app/assets/web/notices.js) 和 [iOS](ios/web/notices.js) 查看。
