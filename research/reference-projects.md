# Reference projects for an on-device baduk (Go) AI app on Android

Research date: 2026-12-09

**The app to build:** photograph a real board with the phone camera, read the position from the photo, and analyse it with an AI engine that runs on the phone itself (no cloud API).

**This report:** the GitHub projects worth studying or reusing before building, ranked by category, then measured phone speeds, the network choice, a licence map, a recommended architecture, known pitfalls and a build order.

---

## 1. Short answer

1. **Use KataGo as the engine.** It is the strongest open-source Go engine. Its code and its official networks carry MIT-style licences, so a closed-source Play Store app is allowed. Every serious phone app found in this research is built on it.
2. **No open-source Android app does both halves well.** You will combine an engine reference with a recognition reference.
3. **Engine references you may copy from:** KataDroid (MIT) and GoAI (MIT).
4. **Recognition code to port:** `CGobanRecog` from the iOS app KataGo Anytime (MIT-style, plain C++ and OpenCV, no Apple code inside it).
5. **Closest finished products:** KataGo Anytime on iOS (open, MIT-style) and go-ai-coach-app on Android (source is public but has no licence, so read it and do not copy it).
6. **Speed is the real engineering problem, not strength.** On a phone CPU the strong b18 network searches only about 6 positions per second, even on the newest Snapdragon. The closed-source app BadukAI reaches 400 to 1,000+ per second by converting networks to run on the phone's NPU (the AI accelerator chip). Its conversion method was never published. KataDroid (with its derivative KataGhost) is the only open project that runs KataGo's search on a phone NPU, and it has only been measured with small, old networks.
7. **Photo recognition is never perfect.** The best published detector reads 44% of boards without any mistake. Every working app lets the user fix corners and stones by hand. Plan that screen from the first day.

### Open these first

| Order | What to open | Why |
|---|---|---|
| 1 | [lightvector/KataGo](https://github.com/lightvector/KataGo), file `docs/Analysis_Engine.md` | The engine and the query format your app will send |
| 2 | [tamaikeiichi/GoAI](https://github.com/tamaikeiichi/GoAI), `app/src/main/cpp/CMakeLists.txt` and `native-lib-katago.cpp` | Smallest working Android build of KataGo |
| 3 | [zhzy0077/KataDroid](https://github.com/zhzy0077/KataDroid), `app/src/main/cpp/katago_jni.cpp` and `tools/prepare_katago.py` | KataGo search with the network on the phone NPU, plus the conversion script |
| 4 | [ChinChangYang/KataGo, branch `ios-dev`](https://github.com/ChinChangYang/KataGo/tree/ios-dev), folder `ios/KataGo iOS/KataGoUICore` | The board recogniser to port, and the best product flow to imitate |
| 5 | [flitsky/go-ai-coach-app](https://github.com/flitsky/go-ai-coach-app), `docs/ENGINE.md` and `app-android/.../vision/` | The closest Android analogue of your product, with measured phone timings (read only) |

---

## 2. How to read this report

**Check level of each fact**

| Mark | Meaning |
|---|---|
| **[A]** | Checked against the primary source (repository clone, release page) by two independent auditors, or by three votes in the first run |
| **[B]** | Checked by one auditor |
| **[C]** | Found by one search agent; I then re-checked the licence, last commit date, key files and any quoted benchmark myself |
| **[D]** | Read from the source once, not independently checked |

**Licence marks**

| Mark | Meaning |
|---|---|
| ✅ | Reusable in a closed-source app (MIT, Apache-2.0, BSD). Keep the copyright notices. |
| 📖 | Study only. GPL and AGPL would force your whole app to be open source. |
| ⛔ | No licence file. Legally this means no permission at all: read it, never copy it. |

**Words used**

- *Visit*: one position examined by the search. More visits per second means stronger and more reliable analysis in the same thinking time.
- *Network names*: `b18c384nbt` means 18 blocks, 384 channels. `tf3-b11c768` is a newer transformer network. Bigger is stronger and slower.
- *NPU*: the AI accelerator in modern phone chips (Qualcomm Hexagon, MediaTek APU).
- *JNI*: the bridge that lets Kotlin call C++ inside the same app process.

Star counts are from 2026-12-09. Most relevant projects are new (2026) and have few stars, so stars are a poor guide here. The ranking uses relevance, licence, whether the app really ships, and how much of it you can reuse.

This is a technical reading of licences, not legal advice.

---

## 3. Ranked reference projects

### 3.1 The engine itself

**[lightvector/KataGo](https://github.com/lightvector/KataGo)** ✅ MIT-style [A]

- 5,343 stars, 791 forks, active (commit on master on 2026-12-09). GitHub shows the licence as "Other" only because of a preamble; the text is MIT-style. Third-party code under `cpp/external` keeps its own licences.
- Current version: v1.18.2 (2026-08-30; the release assets of that tag are CUDA-only, v1.18.1 of 2026-08-24 carries the other backends). v1.17 added transformer networks. v1.18 added an ONNX Runtime backend and the `dumponnx` command.
- **No Android support upstream.** No ARM build, no prebuilt binaries except Windows and Linux x64, and no phone backend (no NNAPI, QNN, XNNPACK). Of the official backends, the Android ports that work well all use Eigen (CPU); OpenCL can be made to build but behaves badly on phones (section 4). The Eigen build has an AVX2 switch for x86 and no ARM/NEON switch.
- Needs C++17.
- **The analysis engine is the interface you want.** [B] It accepts a position with no move history: `initialStones`, `initialPlayer`, `rules`, `komi`, `boardXSize`, `boardYSize` and an empty `moves` list. It returns, per candidate move, visits, win rate, score lead and the expected sequence, plus optional ownership (territory). A photo gives you exactly such a position. The GTP alternative is `set_position` followed by `kata-analyze`.
- **`katago dumponnx`** exports a network to ONNX (opset 20, 32-bit floats; inputs `InputSpatial`, `InputGlobal`, `InputMask`). [B] It only exists in builds compiled with the TensorRT or ONNX backend, so you run it on a PC. Board size is fixed at export time (default 19; smaller boards still work through the mask input). The outputs are raw values that must be multiplied by a scale stored in the model metadata. Input encoding and search stay outside the exported graph.
- Optional extra: the human-style network `b18c384nbt-humanv0.bin.gz` (99 MB) can suggest what a player of a given rank would play (`-human-model`, setting `humanSLProfile`, for example `rank_5k`). [B]

Networks are covered in section 5.

### 3.2 Android engine ports

| Rank | Project | Licence | KataGo runs as | Computes on | Level |
|---|---|---|---|---|---|
| 1 | [zhzy0077/KataDroid](https://github.com/zhzy0077/KataDroid) | ✅ MIT | library inside the app (JNI) | CPU or NPU through LiteRT | A |
| 2 | [tamaikeiichi/GoAI](https://github.com/tamaikeiichi/GoAI) | ✅ MIT | library inside the app (JNI) | CPU (Eigen) | A |
| 3 | [leozwang/weiqi](https://github.com/leozwang/weiqi) | ✅ Apache-2.0 | library inside the app (JNI) | GPU (OpenCL), falls back to CPU | C |
| 4 | [acristescu/OnlineGo](https://github.com/acristescu/OnlineGo) | 📖 GPL-3.0 | separate process | CPU (Eigen) | A |
| 5 | [liyuzhou79-star/TuxunGo](https://github.com/liyuzhou79-star/TuxunGo) | 📖 GPL-3.0 | separate process | CPU (Eigen) | B |
| 6 | [snailtrailorg/AndroidGo](https://github.com/snailtrailorg/AndroidGo) | ✅ MIT (own code only) | library inside the app | CPU or GPU (OpenCL) | C |
| 7 | [Bianim/KataGhost](https://github.com/Bianim/KataGhost) | ✅ MIT | same as KataDroid | same as KataDroid | B |
| 8 | [karino2/PaooGo](https://github.com/karino2/PaooGo) | 📖 GPL-3.0 | library inside the app (JNI) | CPU (Eigen) | B |
| 9 | [ChuiShui233/KataGO_Android](https://github.com/ChuiShui233/KataGO_Android) | ⛔ none | process (CPU) or JNI (GPU) | GPU through OpenCL-on-Vulkan | B |
| 10 | [KataGo pull request 978](https://github.com/lightvector/KataGo/pull/978) | — | unmerged scaffold | GPU (OpenCL) | B |

**1. KataDroid** — 31 stars, created 2026-10-01, last commit 2026-10-14, stable v1.0.1, pre-release v1.1.0-rc.1. Kotlin, Compose, C++.

- Runs the unmodified rules, input features and search of official KataGo v1.18.2 inside the app through JNI (`app/src/main/cpp/katago_jni.cpp`). Only the network evaluation is replaced: LiteRT 2.2.0 with XNNPACK (CPU), Qualcomm QNN (NPU) and an experimental MediaTek path.
- Maintainer benchmarks (500 visits, 1 search thread, batch 1): Snapdragon 8 Elite NPU 776 visits/s with b6c96 and 500 with b10c128. Dimensity 9300 NPU 340 and 273. Dimensity 9300 CPU 95 and 21.
- Conversion tools are in the repo: `tools/prepare_katago.py` (KataGo `dumponnx`, then onnx2tf 1.28.8 to TFLite, then a comparison against ONNX Runtime), `tools/optimize_tflite.py`, `tools/package_model.py`.
- Fully offline (no INTERNET permission). SGF files with variations.
- Limits:
  - It bundles only the 2020 networks b6c96 and b10c128. Larger networks (tf2-b10c384, tf3-b10c512, tf3-b11c768; about 81, 197 and 525 MB as packages) can be imported in the pre-release, were validated on CPU only, and have no published speed. Transformer networks fail to compile for the LiteRT GPU path.
  - The model adapter accepts only model versions 8 (old networks) and 17 (transformers), so the popular b18c384nbt needs adapter work (seen in the KataGhost derivative [B]).
  - Qualcomm's `qnn-runtime:2.47.0` is an unconditional dependency. Every arm64 build ships 19 proprietary Qualcomm libraries (about half of the 131 MB APK) under the Qualcomm AI Hub licence. Read those terms before you distribute.
  - Search starts from bare `SearchParams()` instead of KataGo's tuned defaults.
  - 19x19 only, Android 13 or newer, no camera, one maintainer who has been silent since 2026-10-14. Building needs AGP 9.4.1, JDK 25, API 37.

**2. GoAI** — 1 star, created 2026-10-25, 109 commits, last 2026-12-08, published on Google Play (`com.tksoft.goai`).

- The simplest complete example. Gradle and CMake compile 75 KataGo source files of v1.18.2 into `libkatago.so` (`app/src/main/cpp/CMakeLists.txt`: `USE_EIGEN_BACKEND`, `EIGEN_MPL2_ONLY`, `NO_GIT_REVISION`, `NO_LIBZIP`, `COMPILE_MAX_BOARD_LEN=21`, `-std=c++17 -O3`, 16 KB pages).
- `native-lib-katago.cpp` runs KataGo's GTP loop inside the app by swapping the standard input and output streams. Kotlin side: `KataGoEngine.kt`, `GtpClient.kt`, `GameViewModel.kt`.
- Ships the strong network `kata1-b18c384nbt-s9996604416-d4316597426` (98 MB), a 9x9 b18 network and b10c128 as the fast one. About 210 MB, downloaded at build time.
- arm64-v8a and x86_64, minimum Android 7 (API 24). The vendored KataGo is identical to upstream in 210 of 211 files.
- Limits: CPU only, so b18 is slow (the code comments give about 0.9 s per move at the smallest time budget on 19x19, against 0.13 s with b10). One engine per process. No benchmarks, CI, tags or GitHub releases. No camera. The JNI wrapper was ported from the author's own GPL-3.0 shogi app; the GoAI repository itself is MIT.

**3. leozwang/weiqi** — 0 stars, 60 commits from 2026-05-17 to 2026-10-27, published on Google Play (`com.cwave.weiqi`).

- KataGo 1.16.4 inside the app. `src/java/com/cwave/weiqi/katago/katago_bridge.cpp` creates KataGo's `NNEvaluator` and `AsyncBot` objects directly and exposes four calls: init, sendGtpCommand, getBoardState, shutdown.
- Tries the GPU first through a small proxy that loads the phone vendor's `libOpenCL.so` at run time (`third_party/katago/external/opencl/opencl_proxy.cpp`), and falls back to a CPU build when no usable GPU is found (`GameFragment.kt`).
- Why look: the permissive example of calling KataGo classes directly, and of a GPU-then-CPU fallback.
- Limits: built with Bazel, not Gradle. The whole UI is one 2,438-line file. Only the b10c128 network. A release signing key is committed in the repository. The README speed claim names no device. No SGF, no camera.

**4. OnlineGo** — 255 stars, 66 forks, since 2017, last commit 2026-11-18. The most mature Android Go app with KataGo on the device.

- KataGo is built as an executable, shipped as `app/src/main/jniLibs/<abi>/libkatago.so`, and started with `ProcessBuilder` in analysis mode. The app talks JSON over the process pipes.
- Read `app/src/main/java/io/zenandroid/onlinego/ai/KataGoAnalysisEngine.kt` for a complete analysis client: the query carries setup stones as `initialStones` and later moves as `moves`, and replies are matched by id.
- Needs `jniLibs.useLegacyPackaging = true`. Build notes: `docs/KATAGO_HUMAN_SL_IMPLEMENTATION_PLAN.md`, which points to [acristescu/PaooGo](https://github.com/acristescu/PaooGo), branch `251101a_humansl`.
- KataGo 1.16.3 on CPU; networks b15c192 (36.9 MB) and the human-style network (99 MB); at most 40 visits are used. The maintainer notes that b10c128 and smaller networks play degenerate openings.
- GPL: learn the design, do not copy code into a closed app. Also do not copy its omission: it never sets `initialPlayer`.

**5. TuxunGo** — 2 stars, created 2026-11-19, 179 commits, extremely active (v2.87.0 on 2026-12-09).

- Contains a complete, repeatable NDK build of KataGo in GitHub Actions (`.github/workflows/build-debug.yaml`, lines 50 to 61). The option list is the most useful thing in the repo:

```bash
cmake -B build-android \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-29 \
  -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release \
  -DUSE_BACKEND=EIGEN \
  -DUSE_OPENSSL=OFF \
  -DNO_GIT_REVISION=ON \
  -DCMAKE_C_FLAGS="-DBYTE_ORDER=1234 -DLITTLE_ENDIAN=1234 -DBIG_ENDIAN=4321" \
  -DCMAKE_CXX_FLAGS="-DBYTE_ORDER=1234 -DLITTLE_ENDIAN=1234 -DBIG_ENDIAN=4321" \
  -DEigen3_DIR="$EIGEN_DIR"
```

- The three byte-order defines matter: without them an NDK build misreads network files (see pitfall 1).
- Engines run as separate processes with crash detection and restart (`KataEngine.kt` for GTP, `AnalysisEngine.kt` for analysis). Bundles b10c128 and the human-style network, offers b18 as a download, lets the user import networks, and has a visits-per-second test per network.
- Limits: KataGo 1.15.3, which cannot load transformer networks. One author. No camera.

**6. snailtrailorg/AndroidGo** — 0 stars, 135 commits from 2026-05-29 to 2026-06-18, v2.0.0.

- Builds KataGo 1.16.5 twice, as `libkatago_cpu.so` (Eigen) and `libkatago_gpu.so` (OpenCL), and loads either one inside the app.
- Its release notes are honest about phone GPUs: on an Adreno 740, one 9x9 move at the lowest level took 10.9 to 13.8 s, forcing 16-bit floats hung the engine, and the app warns the user to expect 20 to 300 s per move.
- Careful: the repo also contains GNU Go under GPL-3.0 (`jni/gnugo`). Take only the KataGo parts.

**7 to 10, briefly**

- **KataGhost**: KataDroid's full history plus 43 commits (last 2026-12-02). Same design. Proof that KataDroid can be forked and kept building. No benchmarks of its own.
- **PaooGo**: KataGo 1.16.3 as a JNI library, from the fork [karino2/KataGo](https://github.com/karino2/KataGo), branch `android_fork` (`add_library(katago SHARED)`, Eigen 3.4.0). OnlineGo's build descends from it.
- **ChuiShui233/KataGO_Android**: KataGo 1.17.2 on the phone GPU through clvk (OpenCL on top of Vulkan). An interesting experiment with a 78.5 MB driver, no speed numbers, a dead download host and crashes with human-style networks. The README says MIT but there is no licence file.
- **Pull request 978**: an unmerged, unreviewed scaffold. Valuable only for the bugs it documents (section 8).

**Not KataGo ports, though they look like it**

- [kaya-go/kaya](https://github.com/kaya-go/kaya) (📖 AGPL-3.0) runs a KataGo network through ONNX Runtime with its own tree search, not KataGo's, and leaves six input planes (ladders, pass-alive areas) empty. [A]
- [THERentropy/Katrain-Go](https://github.com/THERentropy/Katrain-Go) (📖 AGPL-3.0) runs the search in JavaScript inside a WebView. [B]
- [sanderland/shape](https://github.com/sanderland/shape) (✅ MIT) evaluates the network once per move and does no search. [C]
- Leela Zero and its Android ports (LazyBaduk, leelaApplication) are GPL-3.0 and stale: the last Leela Zero release is from 2019. [D]

### 3.3 Reading the board from a photo

| Rank | Project | Licence | Language | Method | Board sizes | Level |
|---|---|---|---|---|---|---|
| 1 | `CGobanRecog` in [ChinChangYang/KataGo `ios-dev`](https://github.com/ChinChangYang/KataGo/tree/ios-dev) | ✅ MIT-style | C++17, OpenCV 5 | classical image processing | 9, 13, 19 | A |
| 2 | [OliverBenz/Tengen-Go](https://github.com/OliverBenz/Tengen-Go), folder `src/vision/core` | ✅ Apache-2.0 (that folder only) | C++, OpenCV 5 | image processing plus a small network for stones | 13, 19 in its data | C |
| 3 | [hauensteina/kifu-cam](https://github.com/hauensteina/kifu-cam) | ✅ MIT | C++, OpenCV, CoreML | image processing plus two tiny networks | 19 | A |
| 4 | [leonardost/kifu-recorder](https://github.com/leonardost/kifu-recorder) | ✅ MIT | Java, OpenCV for Android | classical image processing | — | B |
| 5 | [Artemarius/DocShot](https://github.com/Artemarius/DocShot) | ✅ MIT | Kotlin, CameraX, OpenCV | capture screen template (not Go) | — | C |
| 6 | [zhangbin2025/weiqi-photo](https://github.com/zhangbin2025/weiqi-photo) | ✅ MIT code, weights non-commercial | Python, browser | training recipe for a stone classifier | 19 | C |

**1. CGobanRecog** (inside the iOS app KataGo Anytime; folder `ios/KataGo iOS/KataGoUICore`, Swift package `GobanRecogKit`)

- 25 files, about 7,400 lines of C++17. It includes only the C++ standard library and OpenCV 5.0.0 (core, imgproc, geometry; flann at link time). No Apple headers. The repository's MIT-style licence covers it.
- Method: edge detection, line detection, contours and a perspective transform. It decides the board size by testing the 9, 13 and 19 hypotheses, then classifies each intersection by brightness and colour against the nearby wood colour. Below a confidence floor it refuses to answer and reports a reason, instead of guessing.
- Input: a BGR image with the long side at most 1280 pixels. About 2 s per photo. Not safe to call from two threads at once.
- Limits: no published accuracy (the author's Python reference and 600-image test set are not in the repo). It builds only with Swift Package Manager, so you write the CMake file and the JNI wrapper yourself. The camera guide and image decoding around it are Apple code and must be rebuilt with CameraX.

**2. Tengen-Go, `src/vision/core`** — 0 stars, 624 commits since 2025-07, last commit 2026-12-05.

- The repository is AGPL-3.0, but its `REUSE.toml` licenses `src/vision/core/**` and its tests as Apache-2.0 (I read that file).
- Contains a board finder, a grid finder and a 377 KB stone classifier (`resource/models/stoneNet.onnx`; 32x32 colour patches in, empty/black/white out) run through OpenCV's `dnn` module (`src/stoneClassifier.cpp`).
- Limits: the author rates board detection as experimental and assumes a fixed camera. Desktop only (Linux and Windows, Qt). The labelled photos are AGPL, so you cannot train a closed app's model on them. The reported zero errors on 3,250 patches are on the author's own test sets.

**3. kifu-cam** — iOS app, 14 stars, last commit 2025-07-28. The README explicitly invites reuse.

- Hybrid method: OpenCV steps plus two tiny networks, `nn_io` (where is the board) and `nn_bew` (black, empty or white for each 23x23 crop, 361 calls per board).
- Reusable C++ without iOS includes, about 4,450 lines: `Utils/Ocv.cpp`, `Utils/Common.cpp`, `KifuCam/BlobFinder.cpp`, `Helpers.hpp`, `Clust1D.hpp`, `Perspective.hpp`.
- Limits: 19x19 only. The pipeline driver is Objective-C++ (`CppInterface.mm`) and must be rewritten. The models are CoreML files; `nn_bew` exists only in that format. The training data was never published. Its analysis is not on-device: it calls the author's server.

**4. kifu-recorder** — 29 stars. The only permissive recogniser written for Android.

- Records a live game to SGF with the camera. Java classes under `app/src/main/java/br/edu/ifspsaocarlos/sdm/kifurecorder/processing/`: `InitialBoardDetector`, `CornerDetector`, `BoardDetector`, `StoneDetector`.
- Limits: last code commit 2019-08-08 (compiles against API 28, OpenCV 3.4.1 not included). The author's monograph reports 58 of 66 photos read correctly; it fails when many stones hide the grid and needs bright light and a tripod.

**5. DocShot** — not about Go, but the best current template for the capture screen: CameraX frames into OpenCV, live four-corner detection with smoothing (`camera/FrameAnalyzer.kt`), corner handles the user can drag with a magnifier (`ui/CornerAdjustScreen.kt`), perspective correction (`cv/Rectifier.kt`) and sub-pixel corner refinement (`cv/CornerRefiner.kt`). Kotlin and Compose, published on Google Play, last commit 2026-04-03.

**6. weiqi-photo** — a small, repeatable training recipe: a 136,000-parameter network on 40x40 patches of the straightened board gets 99.47% of intersections right on real photos. Use the recipe with your own photos. Do not ship its weights: they were trained on the non-commercial Gomrade data. The user clicks the four corners by hand.

**Study only**

- **go-ai-coach-app** ⛔ [C]: a full recognition package in pure Kotlin (`OpenCvLattice.kt`, `BoardHomography.kt`, `GridStoneDetector.kt`, `StoneNet.kt`).
- **[sgcaoz/mastergo](https://github.com/sgcaoz/mastergo)** ⛔ [B]: wood-colour contour proposes the corners, the user drags them, then circle detection and a brightness threshold find the stones. Board size is chosen by hand.
- **[kaya-go/moku](https://github.com/kaya-go/moku)** 📖 AGPL-3.0 [B]: an object detector (RT-DETR) for stones and corners. 81 to 83 MB model, 0.65 to 0.7 s per image on one desktop CPU thread. Its newest version reads only 42% to 47% of boards perfectly; corners fail on 20% to 26% of photos. Its authors found that the usual detection score (mAP) does not predict whether the whole board is right.

**Older projects, low value today** [D]: CmdrDats/igoki (desktop, Clojure, last code 2021), tomasmcz/imago (Python 2.7, 2018), skolchin/gbr (MIT, Python, hand-tuned parameters), hanysz/img2sgf (printed diagrams only, no licence), stassev/go-iris (GPL-3.0, browser; has small models and a Blender image generator).

**Why the correction screen is required:** a classifier that is right on 99.5% of intersections still makes about 2 mistakes on a 361-point board (my arithmetic from the weiqi-photo figure), and one wrong stone can change the best move.

### 3.4 Apps that already do both halves

| Rank | Project | Platform | Licence | Recognition | Engine | Level |
|---|---|---|---|---|---|---|
| 1 | [KataGo Anytime](https://github.com/ChinChangYang/KataGo/tree/ios-dev) | iOS, macOS | ✅ MIT-style | photo, camera or file; tap a stone to fix it; manual grid adjustment | KataGo C++ inside the app; Apple-only network backend | A |
| 2 | [flitsky/go-ai-coach-app](https://github.com/flitsky/go-ai-coach-app) | Android, iOS | ⛔ none | live camera, gallery, correction | KataGo 1.16.4 on CPU as a child process | C |
| 3 | [sgcaoz/mastergo](https://github.com/sgcaoz/mastergo) | Android, iOS (Flutter) | ⛔ none | semi-automatic, corners confirmed by hand | KataGo 1.18.1 on CPU as a child process | B |
| 4 | [kaya-go/kaya](https://github.com/kaya-go/kaya) | desktop, web | 📖 AGPL-3.0 | Moku detector plus classical steps | ONNX Runtime with its own search | A |
| 5 | [BadukAI](https://github.com/aki65/aki65.github.io) | Android | closed source | user enters line counts and visible edges, then fixes stones | KataGo 1.18.2 with NPU-converted networks | A, B |
| 6 | [THERentropy/Katrain-Go](https://github.com/THERentropy/Katrain-Go) | Android (WebView) | 📖 AGPL-3.0 | manual tracing over an aligned photo | 8-bit b18 network, search in JavaScript | B |

- **KataGo Anytime** is the best product reference. 48 stars, last commit 2026-11-27 (activity fell from 300+ commits a month in summer to 8 in November). b18 and the human-style network are built in, default 2 search threads. Its network backend (Core ML, MLX) cannot be used on Android; the flow and the recogniser can.
- **go-ai-coach-app** is the closest Android analogue. 2,042 commits since 2026-05-31, version 1.8.10 on 2026-12-09. Its build files name the b18 network, run on CPU. Its `docs/ENGINE.md` explains, with measurements, why it uses GTP for some difficulty levels and the analysis interface for others. Its build script (`scripts/build-katago-android-spike.sh`) pins KataGo 1.16.4, Eigen 3.4.0 and NDK 27.1.
- **mastergo** uses the tf2-b10c384 transformer network (38 MB) on CPU, with only 2 visits for photo analysis. It is on Google Play, but the repository does not build as it stands (the engine binary and network are not in it).
- **Kaya** documents an Android build that was never released (no APK in 52 releases). 137 stars.
- **BadukAI** is the performance benchmark for this whole field; see section 4. Its repository holds only the website and the binaries.

### 3.5 Board UI, rules and game records (Kotlin)

| Rank | Project | Licence | What you get | Level |
|---|---|---|---|---|
| 1 | [chei/turnzen](https://github.com/chei/turnzen) | ✅ MIT | Android-free module `core-game` (board, rules, scoring, dead stones, SGF read and write, 76 tests) and a Compose board `GoBoard.kt` | C |
| 2 | KataDroid and GoAI (above) | ✅ MIT | Compose boards already wired to KataGo output | A |
| 3 | [Ekenstein/haengma](https://github.com/Ekenstein/haengma) | ✅ MIT | The most complete Kotlin SGF library: parser, writer, tree editor with ko and suicide checks | C |
| 4 | [SabakiHQ/Shudan](https://github.com/SabakiHQ/Shudan) and sister libraries | ✅ MIT | JavaScript, so design reference only: layered board overlays, game tree, engine controller | D |

- **turnzen**: 289 commits since 2026-09-02, v0.3.31 on 2026-12-09. Its rules cover captures, suicide and simple ko, not superko. Its SGF reader is minimal. Nothing in it knows about KataGo. It is not published as a library, so you copy the module.
- **haengma**: version 2.2.6 on JitPack (`com.github.Ekenstein:haengma:2.2.6`), JVM only, no commits since 2022-07-24. Copy it into your project rather than depend on its upkeep.
- **Shudan** describes the board as stacked layers (stones, markers, ghost stones, heat map, lines). That model fits an analysis overlay well.
- Weaker permissive extras [D]: uestccokey EZBoard, EZSGF, EZGTP (MIT, 2018 to 2019), w4v3/sgfcharm (Apache-2.0, 2020), herzbube/libsgfcplusplus (Apache-2.0, C++), `com.toomasr:sgf4j-parser` on Maven Central (Apache-2.0, Java).
- Do not copy from: Gobandroid (GPL-3.0, dormant since 2022), OnlineGo's `:shared` module (GPL-3.0).
- Not found: a ready Compose board library, or a permissive Kotlin client for KataGo's analysis interface. You write those two pieces.

### 3.6 Getting a network onto the phone NPU

| Route | Shown by | Licence | What it proved | Level |
|---|---|---|---|---|
| `dumponnx`, then onnx2tf to TFLite, run with LiteRT on CPU or NPU | KataDroid `tools/prepare_katago.py` | ✅ MIT | Works for the small convolution networks; 500 visits/s on a Snapdragon NPU with b10c128 | A |
| ONNX, then onnx2tf, then 8-bit TFLite with 200 calibration positions | Katrain-Go `scripts/PIPELINE.md` | 📖 AGPL-3.0 | 8-bit b18 is 27 MB; win rate differs by about 0.001 and the top move agrees in 87.5% to 92% of 24 test positions; no strength test | B |
| PyTorch checkpoint, then ONNX, then MNN | [sanderland/shape](https://github.com/sanderland/shape) `tools/onnx_export/`, `tools/mnn/mnn_parity.py` | ✅ MIT | b18 human-style network at about 104 ms per evaluation on a Galaxy S24+ CPU; includes a test that the converted model matches the original | C |
| PyTorch, then ExecuTorch | [HarangPanul/android_kata](https://github.com/HarangPanul/android_kata) | ⛔ none | The only public record of the strongest transformer network (tf3-b11c768) on Android: 0.63 s per evaluation on a tablet CPU, output equal to KataGo's own within 0.00001. Documents that the LiteRT converter fails on its transformer blocks | C |
| Quantisation-aware training and 8-bit export for transformer networks | [hzyhhzy/KataGo_Transformer](https://github.com/hzyhhzy/KataGo_Transformer) | ✅ MIT | Tooling by the author of a public transformer network; desktop targets only, no ARM or phone results | C |

Vendor documentation that sets the rules [D]:

- LiteRT NPU guide: NPU needs Android 12 (API 31) or newer and arm64. Supported chips are listed per vendor (Snapdragon 8 Gen 1 and newer, Dimensity 7300 and newer).
- ONNX Runtime's Qualcomm provider: the NPU backend runs only quantised (8- or 16-bit integer) models.
- Qualcomm AI Hub: compiles ONNX into TFLite or Qualcomm formats and quantises with 500 to 1,000 calibration samples.
- KataGo's own ONNX backend lists no phone provider at all.

What the closed leader does (BadukAI) [B, D]: 8-bit weights and activations plus fine-tuning; Qualcomm `.dlc` files through Qualcomm's SNPE runtime since 2023; separate `.tflite` files for MediaTek since 2025. The developer measured the cost of 8-bit networks at about 30 Elo at equal playouts (a 400-game match ended 219 to 181 for the original network). The scripts were never published.

### 3.7 Photo datasets

| Dataset | Licence | Content | Use | Level |
|---|---|---|---|---|
| [Gomrade on Kaggle](https://www.kaggle.com/datasets/davids1992/gomrade-dataset-go-baduk-images-with-labels) | CC BY-NC-ND 4.0 | 4.62 GB; about 2,000 images from 62 games; a full 19x19 label per image; clicked corners per game | Private testing only. Do not ship anything trained on it | D |
| [irglbriz/goban_data_set](https://github.com/irglbriz/goban_data_set) | ✅ MIT | 494 photos with 8 corner points each; 3,240 labelled 20x20 patches; two small Keras models | Training a corner detector. Single commit from 2020 | C |
| Tengen-Go photos | 📖 AGPL-3.0 | 82 labelled photos plus 82 test images | Not for a closed app | C |
| Roboflow Universe sets ("Go Game detection", "go-chess 2", "my-go-detection") | reported CC BY 4.0 for two, unknown for one | 236 to 367 photos each with stone and corner boxes | **Not verified**: the site blocked automated reading. Check each licence in a browser first | second-hand |
| kifu-cam training data | never published | — | — | A |

No large, permissively licensed photo set with full positions exists. Plan to collect and label a few hundred photos of your own (different boards, stones, light, angles).

---

## 4. Measured speed on phones

All figures are visits per second on 19x19 unless stated.

| App | Chip | Runs on | Network | Speed | Measured by | Level |
|---|---|---|---|---|---|---|
| KataDroid | Snapdragon 8 Elite | NPU | b6c96 / b10c128 | 776 / 500 | maintainer | A |
| KataDroid | Dimensity 9300 | NPU | b6c96 / b10c128 | 340 / 273 | maintainer | A |
| KataDroid | Dimensity 9300 | CPU | b6c96 / b10c128 | 95 / 21 | maintainer | A |
| BadukAI | Snapdragon 8 Elite | NPU, 8-bit | b18c384nbt | 736 | user, 2024-11 | B |
| BadukAI | Snapdragon 8 Gen 3 | NPU, 8-bit | b18c384nbt | 460 | user, 2023-11 | B |
| BadukAI | Snapdragon 8 Gen 2 | NPU, 8-bit | b18c384nbt | 400 to 540 | users, 2023 to 2024 | B |
| BadukAI | Snapdragon 8 Gen 2 | NPU, 8-bit | b28c512nbt | 195 | user, 2024-11 | B |
| BadukAI | Snapdragon 8 Elite Gen 5 | NPU | optimised 20-block | 1,000+ | user, 2026-12-07 | C |
| BadukAI | Dimensity 9300+ | NPU | optimised 20-block | 1,000+ (8 search threads) | developer, 2026-12-07 | C |
| BadukAI | Snapdragon 8 Elite Gen 5 | CPU | original 10-block | 100+ | user, 2026-12-07 | C |
| BadukAI | Snapdragon 8 Elite class, NPU blocked by the phone maker | CPU | official b18 | about 6 | user, 2026-03 | C |
| BadukAI (2020) | Snapdragon 855+ | GPU, OpenCL | 20-block | about 10 | developer | B |
| BadukAI (2020) | Snapdragon 855+ | CPU | 20-block / 10-block | 9 / 80 | developer | B |
| go-ai-coach-app | Galaxy S22 Ultra (model SM-S908N) | CPU | not named; the app ships b18 | 32 visits in 3.1 s, 64 in 5.0 s, 4 search threads | project docs, 2026-06 | C |
| android_kata | Samsung tablet SM-X730 | CPU | tf3-b11c768 | 0.63 s per evaluation | project docs | C |
| shape | Galaxy S24+ | CPU | b18 human-style | 0.10 s per evaluation | project README | C |
| Katrain-Go | MediaTek tablet | NNAPI / CPU / WebGPU | 8-bit b18 | 0.13 / 0.20 / 0.07 s per evaluation | project notes | B |
| AndroidGo | Adreno 740 | GPU, OpenCL | 9x9 game | 10.9 to 13.8 s per move | release notes | C |

Notes on the table:

- KataDroid's figures are medians of three short foreground runs; the project itself says they do not show sustained speed once the phone heats up.
- The go-ai-coach-app test position (three moves around E5) looks like a small board, so 19x19 would be slower than shown.
- Older BadukAI developer figures for the optimised 20-block network on NPU [A]: Dimensity 9200+ 720, Snapdragon 8+ Gen 1 580, Kirin 9000 500, Snapdragon 888 330, Dimensity 9000 280, Snapdragon 778 120, Snapdragon 855+ 55.

**What the numbers say**

1. **CPU against NPU is about a factor of 100 for the same size of network.** Official b18 on the CPU of a Snapdragon 8 Elite class phone: about 6 visits/s. An 8-bit b18 converted for the NPU of that chip class: 736 visits/s. Both are user reports from different phones, so read this as an order of magnitude. BadukAI's developer reports a factor of 70 for the 28-block network on his own device.
2. **The open LiteRT route does reach the NPU**, at least for small convolution networks (KataDroid: 500 visits/s with b10c128).
3. **Phone GPUs through OpenCL are a dead end.** BadukAI dropped OpenCL after two days in 2020: it was no faster than the CPU, needed about 4 minutes of tuning on first start, and crashed or never finished starting on a Huawei Mate 10 Pro, on Exynos 990 phones and on a PowerVR phone. AndroidGo's own notes show 10+ seconds per move.
4. **Transformer networks are slow on phone NPUs.** BadukAI's 2026 notes say the strongest one (b11c768) was 4 times slower than b10c512 before a later doubling, yet transformers still beat the 28-block network at equal thinking time on the developer's phone. No absolute transformer speed on any phone has been published by anyone.
5. **Open apps without an NPU path settle for very few visits**: OnlineGo at most 40, Kaya 32 by default, mastergo 2 for a photo.
6. **Heat and battery are real.** Users report strong heat at 400+ visits/s; BadukAI added a mode that trades speed for lower temperature. Nobody has published temperature or battery measurements.

---

## 5. Which network to ship

Ratings from [katagotraining.org/networks](https://katagotraining.org/networks/) at equal visits, 2026-12-09. [A]

| Network | Rating | File size | Remark |
|---|---|---|---|
| b6c96 | 9,971.4 | 5 MB | 2020 |
| b10c128 | 11,526.2 | 14.5 MB | 2020, public domain (CC0) |
| b15c192 | 12,226.7 | 37 to 48 MB | 2020 |
| b20c256x2 | 12,905.8 | — | 2020 |
| b40c256 | 13,409.1 | — | |
| b60c320 | 13,551.8 | — | |
| **b18c384nbt** | 13,622.5 | 98 MB | final version `kata1-b18c384nbt-s9996604416-d4316597426` (2024-05); 26.3 million parameters |
| tf2-b10c384 | 13,708.5 | 38 MB | transformer, 10.5 million parameters |
| b28c512nbt | 14,104.9 | 271 MB | size is that of the checkpoint Kaya uses |
| tf3-b10c512 | 14,168.3 | 94 MB | transformer, 28.5 million parameters |
| zhizi-b40c768nbt | 14,514.5 | — | separate licence |
| **tf3-b11c768** | 14,633.5 | 212 to 262 MB | strongest today, 70.4 million parameters |

- KataGo's README recommends the newest b18c384nbt even on weak machines, and describes the small b10 and b15 networks as much weaker but still at professional level or above.
- On desktop GPUs the transformer networks are cheap for their strength (tf2-b10c384 costs about 0.3 of b28, b18 about 0.5). That advantage does not carry over to backends without fast attention: OpenCL and, so far, phone NPUs.
- **Licences** [A]: the `kata1` networks and the human-style network are under KataGo's MIT-style network licence (keep the copyright and permission notice). The 2020 `g170` networks are CC0. The `zhizi` networks have their own MIT-style licence. Networks from outside contributors (lionffen b6c64 and b24c64, FD3, M2) come with no stated terms: do not bundle them.

**Recommendation**

1. First version, CPU only, works on every phone: b10c128 as the fast network and b18c384nbt as the strong one, the same pair GoAI ships. Measure tf2-b10c384 on your own phone too: it is small and rated above b18, but nobody has published its CPU speed on a phone.
2. NPU version: convert b18c384nbt first. It is a plain convolution network, BadukAI proves it runs at 400 to 700 visits/s on Snapdragon NPUs, and convolution networks pass through the open conversion route.
3. The strongest networks (tf3-b11c768, b28c512nbt) only make sense on a phone after an NPU conversion that nobody has published. Treat that as a later research task, not as part of the first release.

---

## 6. Licence map

| Group | Projects |
|---|---|
| ✅ Reusable | KataGo (MIT-style); `kata1` networks (MIT-style network licence); `g170` networks (CC0); KataDroid, GoAI, KataGhost (MIT); leozwang/weiqi (Apache-2.0); AndroidGo own code (MIT); CGobanRecog (MIT-style); kifu-cam, kifu-recorder (MIT); Tengen-Go `src/vision/core` only (Apache-2.0); DocShot, turnzen, haengma, Sabaki libraries, shape, KataGo_Transformer (MIT); OpenCV (Apache-2.0); Eigen (MPL-2.0, with `EIGEN_MPL2_ONLY` as GoAI sets it) |
| ⚠ Extra terms | Qualcomm QNN runtime used by KataDroid (Qualcomm AI Hub licence); `zhizi` networks (own MIT-style licence) |
| 📖 Study only, GPL-3.0 | OnlineGo, TuxunGo, PaooGo, Leela Zero, Gomrade code, go-iris, GNU Go inside AndroidGo |
| 📖 Study only, AGPL-3.0 | Kaya, moku and its weights, Katrain-Go, Tengen-Go outside the vision folder |
| ⛔ No licence | go-ai-coach-app, mastergo, ChuiShui233/KataGO_Android, android_kata, img2sgf, BadukAI (closed) |
| ⛔ Do not ship | Weights trained on Gomrade (non-commercial); networks from outside contributors without terms; a913cb82/go-trainer (it contains BadukAI's closed binary) |

---

## 7. Recommended architecture

```text
Camera (CameraX)
   |  photo
   v
Board finder (C++ / OpenCV)  ---->  user confirms or drags the 4 corners
   |  straightened board image, board size 9 / 13 / 19
   v
Stone reader (colour test first, small network later)
   |  position
   v
Correction screen: tap to fix stones; choose side to move, komi, rules
   |  initialStones + initialPlayer
   v
KataGo (C++, inside the app through JNI): rules, input features, search
   |                         ^
   v                         |
Network backend:  Eigen on CPU (always available)
                  LiteRT on NPU (when the phone allows it)
   |
   v
Result: best moves, win rate, score, expected sequence, territory
   |
   v
Board overlay (Compose)  +  SGF export
```

| Part | What it does | Build it from |
|---|---|---|
| Capture | Preview, still photo, live outline of the board | DocShot pattern (MIT) |
| Board finder | Four corners and board size | Port CGobanRecog (MIT-style). Fallback: the user drags the corners |
| Stone reader | Black, white or empty for each point | CGobanRecog's colour test first. Later a small network trained on your own photos (recipe: weiqi-photo; designs to compare: Tengen-Go `stoneNet`, kifu-cam `nn_bew`) |
| Correction screen | Fix corners and stones; set side to move, komi, rules | KataGo Anytime's flow; DocShot's corner screen |
| Engine core | KataGo search inside the app | KataGo v1.18.2 sources unmodified; GoAI's CMake file and JNI wrapper; KataDroid's `katago_jni.cpp` |
| Backend 1 | CPU, every phone | Eigen, as GoAI builds it |
| Backend 2 | NPU on Qualcomm and MediaTek | KataDroid's LiteRT backend and conversion tools |
| Engine interface | JSON analysis queries | KataGo `docs/Analysis_Engine.md`; OnlineGo's `KataGoAnalysisEngine.kt` as a design to read |
| Board UI | Compose board with overlay layers | turnzen `GoBoard.kt` or KataDroid's board; Shudan's layer model |
| Game record | SGF read and write | haengma or turnzen `core-game` |
| Network delivery | 15 to 270 MB files | Play asset packs or a first-run download, not the APK |

**KataGo inside the app, or as a separate process?**

| | Inside the app (JNI) | Separate process |
|---|---|---|
| Used by | GoAI, KataDroid, weiqi, PaooGo, KataGo Anytime | OnlineGo, TuxunGo, go-ai-coach-app, mastergo, BadukAI |
| Permissive code to copy | Yes (MIT, Apache-2.0) | No (GPL or no licence) |
| NPU through LiteRT | Natural (KataDroid does it) | Awkward |
| Packaging | Normal native library | Needs the executable disguised as `libkatago.so` and legacy packaging |
| Engine crash | Takes the app down | Process can be restarted |

Recommendation: inside the app through JNI. All reusable code and the NPU route point that way. Accept the crash risk and test the engine wrapper hard.

**What a photo cannot tell the engine:** whose turn it is, komi and rules, captured stones, ko state, and the move history. KataGo analyses a bare position without history, but the app must ask for the side to move and the rules.

---

## 8. Pitfalls already found by others

1. **Byte order when building with the NDK.** Without `-DBYTE_ORDER=1234 -DLITTLE_ENDIAN=1234 -DBIG_ENDIAN=4321` the engine misreads network files and stops with `Nan or infinite neural net weight` (KataGo issue 1035, comment of 2026-10-11; TuxunGo's build has the fix; the author of pull request 978 had to byte-swap his models). GoAI instead carries a one-file patch to `neuralnet/desc.cpp`, probably for the same reason (my inference). [B, C]
2. **OpenCL on phones.** Tuner crash on Mali-G710 (KataGo issue 977; the fix, commit 864d444, is only on master and in no release). OpenCL is also several times slower than the other backends on transformer networks, even on desktop GPUs (KataGo issues 1220 and 1238). See also section 4. [A, B]
3. **`dumponnx` is missing from CPU builds.** Run network conversion on a PC with a TensorRT or ONNX build of KataGo. [B]
4. **16 KB memory pages.** Google Play requires it for apps targeting Android 15 or newer on 64-bit devices, and from 2027-02-01 updates that do not comply cannot be released. NDK r28 and newer align correctly by default; older NDKs need `-Wl,-z,max-page-size=16384`. [C]
5. **Target API.** New apps and updates must target Android 16 (API 36) to be submitted to Google Play. [C]
6. **Running an executable.** Since Android 10 an app cannot execute a file from its own data folder. Apps that run KataGo as a process ship it in the APK's native library folder as `libkatago.so` with `jniLibs.useLegacyPackaging = true`. [C]
7. **NNAPI is deprecated since Android 15.** Do not build on it. BadukAI's move from NNAPI to Qualcomm's own runtime in 2023 took one user's phone from about 15 to 400+ visits/s. [B, C]
8. **NPU limits.** Quantised models only on Qualcomm's NPU; the fastest compiled models are specific to one chip; Android 12 or newer; converted networks are fixed to 19x19, so keep a CPU network for 9x9 and 13x13; the LiteRT converter fails on transformer blocks. [C, D]
9. **Phone makers can block the NPU.** On a realme GT8 Pro and an OPPO Pad 4 Pro the system refused BadukAI access to the NPU (the log shows a permission error) and the app fell back to CPU at about 6 visits/s. A user later reported that another app reaches the NPU on the same devices through a different Qualcomm runtime, so the block may depend on the access path. Always keep the CPU fallback and show the user which path is active. [C]
10. **Android 17 skins.** On OneUI 9 and ColorOS 17 BadukAI's engine failed to start with a missing C++ library symbol (`_ZNSt3__113__hash_memoryEPKvm`); seven releases in October and November 2026 worked around it. Test on those phones early. [D]
11. **Search threads on NPU.** Batching brings nothing there: BadukAI measured that a batch of 2 took twice as long as a batch of 1. Its developer advises 2 search threads for Qualcomm networks, and uses 8 on a Dimensity 9300+. Include a small benchmark in the app and tune per phone, as TuxunGo does. [B, C]
12. **App size.** Publishing a single APK is limited to 100 MB. With an app bundle the base module may be 500 MB, each asset pack 1.5 GB and the total 4 GB; above 200 MB users on mobile data see a warning. OnlineGo puts 136 MB of networks inside the app and then copies them to storage, doubling the space used. Play also offers "AI packs" (beta) that can deliver a model per chip. [A, C, D]
13. **Small networks play odd openings.** OnlineGo's maintainer reports degenerate openings with b10c128 and smaller. [A]
14. **Default search settings.** KataDroid starts the search with empty parameters instead of KataGo's tuned defaults. If you start from its code, load a proper KataGo configuration. [A]
15. **Recognition failure modes.** Glare on stones, corners hidden by bowls or hands, warm indoor light, and full boards where stones hide the grid lines. Measure two numbers on your own test photos: share of boards read perfectly, and wrong points per board. [B, D]

---

## 9. Suggested build order

1. **Engine on CPU.** Build KataGo v1.18.2 for arm64 with NDK r28 or newer (GoAI's CMake file, TuxunGo's byte-order defines). Analyse a typed-in position through the JSON interface. Run KataGo's `benchmark` on your own phone with b10c128, b18c384nbt and tf2-b10c384, and pick the network from real numbers.
2. **Recognition alone.** Build CGobanRecog for Android (OpenCV Android SDK, CMake, JNI). Photograph 100 to 200 known positions and measure the two accuracy numbers from pitfall 15.
3. **Join them.** Capture screen, correction screen, analysis overlay, SGF export. This is already a usable app.
4. **NPU backend.** Convert b18c384nbt with KataDroid's tools, quantise it to 8 bits, and measure both speed and strength loss (BadukAI lost about 30 Elo). Keep the CPU path as fallback.
5. **Packaging.** App bundle, networks as asset packs, 16 KB pages, API 36, and a licence screen listing KataGo, the networks, OpenCV, Eigen and any vendor runtime.

---

## 10. What was looked for and not found

- An open conversion of b18, b28 or transformer networks for phone NPUs with published phone speeds. BadukAI's is closed.
- A KataGo fork with an ncnn, MNN, TFLite, NNAPI or QNN backend for Android (122 active forks were checked by name; KataDroid is a separate project, not a fork).
- An Android-native trained board recogniser under a permissive licence.
- A large, permissively licensed photo dataset with full positions.
- A Compose board library, or a permissive Kotlin client for KataGo's analysis interface.
- Any absolute speed of a transformer network on a phone NPU, and any temperature or battery measurement.

---

## 11. How this research was done

- **First run:** five search angles, the top sources fetched, 90 claims extracted, each put to three independent sceptical checkers. It stopped at a usage limit before the final write-up.
- **Continuation (from the stopped step, no repeats):** 17 sources re-audited by independent agents that cloned the repositories and read release pages. 72 claims: 49 confirmed, 23 corrected, none left open. This report uses the corrected versions. Four more search agents then looked for gaps (engine ports, recognition, UI and SGF, conversion pipeline) and returned 20 further candidates.
- **My own checks:** fresh clones of 12 newly found repositories (licence files, commit dates, key files, quoted benchmarks); the Android and Google Play pages behind pitfalls 4 to 7 and 12; BadukAI issues 162 and 182; the download sizes of five network files; and a final comparison of the figures in this report against the raw audit records.
- **Limits:** the Roboflow dataset pages could not be read. Star counts for the newly found repositories come from one agent. Projects marked [C] or [D] had one reader only.

## 12. Sources

**Engine and networks**

- https://github.com/lightvector/KataGo (README, `docs/Analysis_Engine.md`, `docs/GTP_Extensions.md`, `docs/ONNX_Model_Files.md`, releases v1.17.0 to v1.18.2; issues 977, 1035, 1161, 1220, 1238; pull requests 978, 1297)
- https://katagotraining.org/networks/ · https://katagotraining.org/network_license/ · https://katagotraining.org/extra_networks/

**Android engine ports**

- https://github.com/zhzy0077/KataDroid · https://github.com/Bianim/KataGhost
- https://github.com/tamaikeiichi/GoAI
- https://github.com/leozwang/weiqi
- https://github.com/acristescu/OnlineGo · https://github.com/acristescu/PaooGo
- https://github.com/liyuzhou79-star/TuxunGo
- https://github.com/snailtrailorg/AndroidGo
- https://github.com/karino2/PaooGo · https://github.com/karino2/KataGo · https://github.com/kaorahi/KataGo
- https://github.com/ChuiShui233/KataGO_Android

**Recognition and full apps**

- https://github.com/ChinChangYang/KataGo/tree/ios-dev
- https://github.com/flitsky/go-ai-coach-app
- https://github.com/sgcaoz/mastergo
- https://github.com/kaya-go/kaya · https://github.com/kaya-go/moku
- https://github.com/OliverBenz/Tengen-Go
- https://github.com/hauensteina/kifu-cam
- https://github.com/leonardost/kifu-recorder
- https://github.com/Artemarius/DocShot
- https://github.com/zhangbin2025/weiqi-photo
- https://github.com/THERentropy/Katrain-Go
- https://github.com/CmdrDats/igoki · https://github.com/tomasmcz/imago · https://github.com/skolchin/gbr

**BadukAI (closed source, benchmark)**

- https://github.com/aki65/aki65.github.io (releases; issues 18, 107, 116, 126, 134, 157, 162, 164, 178, 182)
- lifein19x19.com forum, thread 17784

**UI, SGF, conversion, data**

- https://github.com/chei/turnzen · https://github.com/Ekenstein/haengma · https://github.com/SabakiHQ/Shudan
- https://github.com/sanderland/shape · https://github.com/HarangPanul/android_kata · https://github.com/hzyhhzy/KataGo_Transformer
- https://github.com/irglbriz/goban_data_set · https://github.com/smolendawid/Gomrade
- https://www.kaggle.com/datasets/davids1992/gomrade-dataset-go-baduk-images-with-labels

**Platform rules**

- https://developer.android.com/guide/practices/page-sizes
- https://developer.android.com/google/play/requirements/target-sdk
- https://developer.android.com/about/versions/10/behavior-changes-10
- https://developer.android.com/ndk/guides/neuralnetworks
- https://developer.android.com/google/play/on-device-ai
- https://support.google.com/googleplay/android-developer/answer/9859372
- https://developers.google.com/edge/litert/next/npu
- https://onnxruntime.ai/docs/execution-providers/QNN-ExecutionProvider.html
