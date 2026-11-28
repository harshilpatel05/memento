# Memento
*Smart Temporary Screenshot Manager*

<div align="center">
  <!-- Note: GitHub requires a PNG/SVG for logos. You can export the ic_launcher_foreground.xml to a PNG and place it in a 'docs' folder, then update this path! -->
  <img src="https://images.openai.com/static-rsc-4/Z1T4G19Vq68zY1Z3x5w2X/image.png" alt="Memento Logo" width="160"/>
</div>

<br>

## Tech Stack
* **Language:** Kotlin
* **UI Framework:** Jetpack Compose (Material 3, Custom Physics Animations, Canvas Rendering)
* **Local Storage:** Room Database, DataStore Preferences
* **Concurrency & Async:** Kotlin Coroutines
* **Background Processing:** WorkManager
* **System Integrations:** WindowManager (Custom global overlays), MediaStore API (Screenshot detection)

---

## What it does
Memento is a robust Android utility application that automatically detects when you take a screenshot and immediately presents a highly polished, interactive "Floating Pill" overlay directly on your screen. 

Instead of letting receipts, memes, or quick notes permanently clutter your photo gallery, Memento allows you to decide their lifespan at the moment of capture. Using a custom physics-based slider (complete with glowing particle effects, haptic feedback, and fluid spring animations), you can quickly assign an auto-delete timer (e.g., 15 minutes, 24 hours, or 7 days), instantly trash the screenshot, or mark it to be kept forever. 

Memento runs silently in the background, automatically cleaning up expired screenshots from your device's storage. It features a fully adaptive navigation system, a dark-themed settings dashboard with live WYSIWYG (What You See Is What You Get) overlay calibration, and a recoverable "Trash" bin to prevent accidental data loss.

## Why I built it
We all take screenshots meant for immediate, short-term use—a Wi-Fi password, a shopping list, a quick snippet of a conversation, or a digital boarding pass. The problem is that we rarely remember to go back and delete them. Over time, these ephemeral images clog up our cloud backups, consume gigabytes of valuable local storage, and make finding actual, meaningful photos a chore. 

I built Memento to solve this digital hoarding problem gracefully. By intercepting the screenshot process with a non-intrusive, butter-smooth gesture interface, Memento transforms the habit of "save and forget" into an automated, self-cleaning workflow. It forces a quick, low-friction decision about an image's permanence, ensuring your primary gallery remains reserved strictly for the memories that actually matter.