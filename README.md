# 🧩 Enigma patches

Add-on patches for use with Morphe, meant to be selected next to the sources you already use:

- **YouTube Music — Maloja Scrobbling:** adds [Maloja](https://github.com/krateng/maloja) as a scrobbling
  provider, next to the official [Morphe patches](https://github.com/MorpheApp/morphe-patches).
- **Instagram — Video transcript:** copies the transcript of reels and video posts, or transcribes them on the
  phone with Whisper. Made to work next to [Piko](https://github.com/crimera/piko).

Add this source to Morphe: https://morphe.software/add-source?github=ImEnigma2x0/morphe-maloja-patch

## 📝 Instagram: Video transcript

Open the **⋯** menu of a reel or of a video post and tap **Transcript**.

- If Instagram has captions for the video, their text appears right away, ready to select or **Copy**.
- **Transcribe with Whisper** transcribes the audio on the phone. The first time it asks which model to
  download: *Base* (60 MB, more accurate) or *Tiny* (32 MB, faster). The model is kept for the next videos.
- The audio never leaves the phone. The only external download is the model, from
  [Hugging Face](https://huggingface.co/ggerganov/whisper.cpp), and its checksum is verified.
- Only `arm64-v8a` is supported.

## 🎧 YouTube Music: Maloja Scrobbling

The official Morphe `Scrobbling` patch supports Last.fm and ListenBrainz. This patch sends your listens to a
self-hosted Maloja server through its ListenBrainz compatible API. The Maloja settings appear inside the
Morphe **Scrobbling** screen, right after Last.fm.

### How to use

1. Patch YouTube Music with **both** sources selected. Keep the official patches you normally use
   (at least `Settings`, which is applied automatically) and enable `Maloja Scrobbling` from this source.
2. In the patched app open **Settings → Morphe → Scrobbling → Maloja**, enable it, set the
   **Server URL** (for example `https://maloja.example.com`) and your Maloja **API key**, then tap
   **Verify connection**.

### Notes

- Only HTTPS servers are supported. `http://` URLs are upgraded to `https://`.
- Maloja ignores "now playing" updates, so there is no such option.
- Metadata cleanup (tag removal, custom regex, "Artist - Title" parsing) has its own options under Maloja,
  since the official ones are only available while Last.fm or ListenBrainz is enabled.
- Works with the official `Play album songs` patch: the album track title and length are used
  instead of the music video ones.
- Scrobbles are saved on the device before they are sent. Listens made without a connection, or
  while the server is down, are sent later with their original time, as soon as a network connects
  or the app is opened again.
- Works with the offline player of the official `Downloads` patch: downloaded songs played from
  the local downloads screen are scrobbled too, also when offline.

## 🩹 Patches list

<!-- PATCHES_START EXPANDED -->
> **[v1.2.0-dev.1](https://github.com/ImEnigma2x0/morphe-maloja-patch/releases/tag/v1.2.0-dev.1)**&nbsp;&nbsp;•&nbsp;&nbsp;`dev`&nbsp;&nbsp;•&nbsp;&nbsp;2 patches total
<details open>
<summary>📦 YouTube Music&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

**🎯 Supported versions:**

| 🧪&nbsp;9.43.51 | 🧪&nbsp;9.42.52 | 🧪&nbsp;9.41.52 | 9.30.53 | 9.20.53 | 9.15.51 |
| :---: | :---: | :---: | :---: | :---: | :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Maloja Scrobbling](#maloja-scrobbling) | Adds Maloja as a scrobbling provider. Requires the official Morphe patches to be applied as well, so the settings appear in the Scrobbling screen. |  |

</details>

<details open>
<summary>📦 Instagram&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

**🎯 Supported versions:**

| 458.0.0.58.163 |
| :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Video transcript](#video-transcript) | Adds a Transcript option to the menu of reels and video posts. It copies the Instagram captions when there are any, or transcribes the video on the device with Whisper. |  |

</details>

<!-- PATCHES_END -->

## 🛠️ Building locally

Building needs JDK 21 and an Android SDK.

- Run `./gradlew buildAndroid`
- The built patches `.mpp` file is found in `patches/build/libs/patches-*.mpp`
- Import it as a local source in Morphe Manager, or patch with
  [Morphe Desktop](https://github.com/MorpheApp/morphe-desktop) together with the official bundle.

The Whisper libraries are committed prebuilt. To rebuild them, get
[whisper.cpp](https://github.com/ggml-org/whisper.cpp) v1.9.6 and run `native/build.sh` with `ANDROID_HOME`
(NDK 28.2.13676358 and CMake 3.22.1) and `WHISPER_DIR` set.

Releases are built locally: final releases from `main` and pre-releases from `dev`.

## 📜 License

Licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE).
