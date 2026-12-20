# Sora AI Assistant

**Offline voice calling for Android · English and Hindi · Dual SIM**

Sora lets you choose a contact and a SIM by voice. It recognizes speech on your phone, reads back the contact’s name, the last four digits and the selected SIM, then waits for confirmation. Voice recognition works offline. Placing a call still requires cellular service.

| Language | Try saying | Confirm | Cancel |
| --- | --- | --- | --- |
| English | “Hello Sora, call Mom using SIM two” | “Yes confirm” | “Cancel” |
| हिन्दी | “हेलो सोरा मम्मी को सिम दो से कॉल करो” | “हाँ पक्का” | “नहीं” |

> **Try practice mode first.** Leave **Allow real calls** off to test a command without dialing. Sora cancels after 15 seconds without confirmation. It cannot verify who is speaking, so keep real calls off during unattended use.

## Requirements and privacy

- **Device** — Android 12 or later, ARM64 or x86-64, cellular calling and at least 1 GB free for installation and extracted assets.
- **Privacy** — No internet permission or analytics. Sora does not save microphone recordings. Contact nicknames stay in the app’s private preferences, keyed by contact data ID and number.
- **Status** — Personal, noncommercial prototype. Version 0.3 targets Android 15 and uses the same test certificate as 0.2. Physical-device calling remains unverified.

## Start here

1. Install the APK on a compatible device. Pick English or Hindi and press **Test voice**. The prompt uses media volume. If you are connected to headphones, the audio may play there. The slider ranges from 75% to 110% of Sora's bundled pace. Set the slider before starting.
2. Press **Check both SIMs** and grant Phone access. The requested SIM must show a matching account. SIM numbers refer to Android's active logical slots. If a carrier is missing, check whether the slot is active in Settings. Sora won't guess a different SIM.
3. Leave **Allow real calls** off for one test. Press **Start listening** and grant the requested permissions. Wait for the spoken ready prompt to finish. Say “Hello Sora, call Mom using SIM two” using a name in your contacts. Alternatively say “Hello Sora”, wait for the prompt and say “on SIM two”, then wait and say the name. The reverse order also works. In Hindi try “हेलो सोरा मम्मी को सिम दो से कॉल करो”.
4. Wait for the name, last four digits and SIM to finish. You have 15 seconds to say “yes confirm” or “हाँ पक्का”. You can also use the on-screen button. Cancel with “cancel” or “नहीं”. Silence cancels the request. Practice mode never sends a call.
5. Stop listening, turn on **Allow real calls** and restart. Use a consenting contact. Check the call history for the outgoing SIM before relying on the feature. The phone or carrier can still reject the request, override routing or display a prompt. A call request does not guarantee a connection. Never retry automatically.
6. If the offline vocabulary misses a name, stop listening and set a common spoken nickname such as Mom or मम्मी. Restart after changing contacts. To bypass speech entirely, stop listening, select **Choose a contact and SIM**, choose the number and SIM, and confirm. Keep **Allow real calls** on for actual dialing.

## Limits

The assistant does not verify the speaker. Anyone nearby, including recorded audio, could confirm calls while the phone is locked. Spoken readback reveals the contact and four digits. Persistent listening consumes battery and may be interrupted by the device. Start the microphone service from the open app after restarting your phone. Do not rely on it for emergencies.

Vosk recognizes a restricted vocabulary on the device. Similar names can still be confused. Pre-rendered speech is mono 22,050 Hz PCM. Sora reads arbitrary supported contact keys through offline Piper voices with sherpa-onnx. The output is a spoken key or nickname and may differ from the full name on the screen. First use can take longer while the models unpack. Voice pace does not depend on the system TTS engine.

## Build

Use Linux x86-64, Java 21, Bash, curl, tar, bzip2, zip, unzip and sha256sum. Review applicable Android and third-party license terms. Run from the extracted directory.

    bash setup.sh
    bash build.sh
    bash test.sh

The setup downloads pinned dependencies, verifies hashes and generates a new local test key with a public test password. A local rebuild has a different signature from the supplied APK. Do not use this key for production. Do not upload private signing keys. The app source is offered under GPL-3.0-or-later. See assets/COPYING.txt, assets/NOTICE.txt, model cards and individual dependency terms. The bundled Hindi materials are for noncommercial use under CC BY-NC-SA 4.0. Prompt PCM and synthetic test inputs are included for reproducibility.

## Verification

    python -m pip install vosk==0.3.45 numpy
    bash replay.sh
    python verify_audio.py

Test.java exercises the production dialog, contact matching and dispatch code with a fake modem. The replay feeds separate synthetic English and Hindi recordings into desktop Vosk in 100 ms chunks. It checks confidence, parses the resulting text via the Java dialog and verifies the mock call request or cancellation. It uses a small test address book. It does not exercise the physical microphone, speaker, mobile network or lock screen. The audio script checks the final package CRCs and models, then extracts example WAVs from its prompt bytes. The WAVs include pauses between phrases and digits.

The optional probe directory is an Android instrumented test for the specified isolated x86-64 Android SDK software emulator only. It is excluded from the personal APK. On that emulator only, it tests media playback and submits one fictional number to the virtual modem on SIM 1 when that line is available. Do not run on physical devices.

### Android 16 simulation

After building, run these steps inside the validation directory on Linux x86-64 with Java 21.

    bash prepare.sh
    bash run.sh

The extra test harness uses Robolectric 4.16.1 (API 36) and substitutes the Linux Vosk JNI library 0.3.45 for Android's 0.3.75 native binding. The tests create simulated accounts in reverse order using non-slot subscription IDs. They verify startup, audio recognition through the listening loop for Mom and मम्मी, PCM written to a simulated audio track, cancellation, practice mode, changed SIM and the outgoing number and phone account recorded by Robolectric. The microphone, audio clock, contacts, SIM accounts and phone service are simulated. Other names generated dynamically depend on the bundled on-device synthesis engine. The sample clips use built-in Mom and मम्मी readbacks.

An earlier Linux run crashed in the desktop OpenBLAS library. The supplied harness preloads that same native library with a fixed CPU configuration. All four Android 16 simulation tests passed with this setup. The test setup does not alter the signed app. A separate Android 12 software emulator timed out twice at system startup before the package could be installed. No physical device, cellular call, HyperOS lock screen or mobile audio output was verified.
