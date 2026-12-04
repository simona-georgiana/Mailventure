# Mailventure — Kotlin Multiplatform Contest Essay

> **Draft for submission.** Replace the three bracketed paragraphs with your own
> background. Keep the finished essay at roughly 300 words (the bracketed text
> is not counted yet). The rules ask for your educational and professional
> background, your coding experience, relevant hobbies, the idea behind the
> project, and the technologies used.

[Educational background: write two or three sentences about your degree, your
institution, and what you are currently studying.]

[Professional and coding background: write two or three sentences about the
languages, frameworks and tools you have worked with, the kind of projects you
have built, and what you enjoy most about programming.]

[Optional hobby: one sentence about something personal that connects to the
project, such as letter writing, travel, maps or illustration.]

Mailventure is a letter-delivery app built with Kotlin Multiplatform. The idea
comes from the feeling of sending a physical letter: once it leaves your hands,
you cannot take it back, and the wait is part of the message. Instead of instant
chat, every letter has a route, a transport, a messenger personality and an
adventure level. The sender chooses an origin and a destination, and the letter
travels across a hand-drawn world map in real time. The recipient can follow the
same journey but cannot read the words until the letter arrives.

The app shares its models, journey mathematics and entire Compose Multiplatform
interface across Android, iOS and Desktop. Kotlin's `expect`/`actual` mechanism
provides the small platform-specific pieces, such as the current time and back
handling. Journey progress is derived from wall-clock timestamps, so a letter
keeps moving while the app is closed. The interface uses a warm, editorial design
system with serif headings, parchment surfaces and custom vector icons drawn
with Compose.

The next milestone adds real accounts and server-backed delivery. Letters will be
stored in a free PostgreSQL backend, and row-level security will enforce the
central rule: the recipient's content stays unreadable until the journey ends.
Replies create a new letter with its own journey, preserving the slow, deliberate
rhythm that makes Mailventure different from a messaging app.
