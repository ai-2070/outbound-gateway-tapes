package app.outbound

/** Plain explanations for someone who has never done this. Shown before a journey, never spoken. */
object Notes {
    private val shared = mapOf(
        "Drop in" to "You lie still while the body gets heavy and you stay awake. Nothing else to do yet.",
        "Prepare" to "Worries go into an imagined box. A few breaths with a long hum quiet the mind. Then you tell yourself what you are here for.",
        "Count to 10" to "The body goes to sleep from the feet up while you count. You only have to stay awake.",
        "Widen" to "You imagine your awareness spreading past your skin, then past the room. If you cannot feel it, pretending is enough.",
        "Return" to "The sound brightens to wake you up. Move slowly, then write down or say what you got.",
    )
    private val own = mapOf(
        "first/Settle" to "Lie or sit still and listen. The slow pulse is the difference between your two ears.",
        "first/Receive" to "Ask one small question in your head, then say the first thing that comes, whatever it is.",

        "ten/Arrive" to "Get comfortable and hear what is going to happen.",
        "ten/The box" to "Imagine a box, put in whatever would distract you, and close the lid. The worries are not gone, only out of the way for now.",
        "ten/The hum" to "Breathe in slowly, then out with a long hum that you can feel in your chest. It gives the mind one thing to do. You can hum very softly.",
        "ten/Your reason" to "A short statement of why you are going in. It sets the direction, and your own words are best.",
        "ten/Let the body sleep" to "You go through the body from the feet to the face, notice each part, and leave it behind. This is the heart of Focus 10.",
        "ten/Stay there" to "A few minutes to get to know it. Heavy, numb, floating or just quiet are all common.",
        "ten/Your way back in" to "You tie the feeling to the number ten and one slow breath, so that you can find it faster next time.",

        "twelve/Feel the edge" to "You look for the border between you and the room, and let it blur.",
        "twelve/Count to 12" to "You imagine growing past your skin, then past the walls. Pretending is a fine way to begin.",
        "twelve/Into the dark" to "You look into the dark behind your eyelids as if it were a space. Anything that shows up is fine, and so is nothing.",
        "twelve/One question" to "A first try at asking. You say whatever comes first and judge it later.",
        "twelve/Your way back in" to "You go from ten to twelve and back, so that you know the way by yourself.",

        "signal/Widen" to "Your awareness spreads past the body. Then you ask your question once, silently, and let it go.",
        "signal/Receive: image" to "Notice the first picture that comes, however odd, and say it. A faint idea of a picture counts.",
        "signal/Receive: words" to "The same with words. They may sound like your own thoughts. Say them anyway.",
        "signal/Receive: knowing" to "Say what you feel you already know about the question, without explaining it.",

        "bodymap/White: outline" to "Picture a white line around your whole body, as if you were looking at a drawing of yourself.",
        "bodymap/Red: blood" to "Imagine your circulation in red, and notice any place that seems dull or draws your attention.",
        "bodymap/Blue: nerves" to "The same with your nerves in blue, from the head down the spine and outward.",
        "bodymap/Yellow: glands" to "The same with organs and glands in yellow. You do not need to know where they all are.",
        "bodymap/Orange: muscle, bone" to "The same with muscle and bone in orange. Tension is often easiest to notice here.",
        "bodymap/Purple: repair" to "Go back to the places you named and imagine sending purple energy into each one. This is the longest part.",

        "intuition/A time you knew" to "Remember a time you just knew something and were right. Find where in your body that sits.",
        "intuition/A time you hoped" to "Now a time you were sure but wrong. Compare the two feelings and say the difference.",
        "intuition/What gets in the way" to "Ask what stops you from hearing the first feeling, then imagine putting it down.",
        "intuition/Your signal" to "Pick one word that brings the true feeling back. You can use it later in daily life.",
        "intuition/Listen" to "Five quiet minutes. Say your word, wait, and speak anything that comes with that feeling.",

        "pattern/See it" to "Picture your pattern as already true, and look around: where you are, what is different.",
        "pattern/Feel it" to "Stop watching and be the person living it, on an ordinary day.",
        "pattern/Set it" to "Say your pattern out loud three times, in the present tense.",
        "pattern/Release" to "Imagine sending it away, and stop thinking about it.",

        "image/The image" to "Picture a pool of warm gold at the base of your spine, or whatever image comes instead.",
        "image/The movement" to "Follow it as it rises up the spine and spreads through the nerves to every part of you.",
        "image/The command" to "Bring your command to mind. Say it to the body, then to the place that needs it most.",
        "image/The result" to "Imagine what is old leaving as grey mist, and look at what remains.",
        "image/Seal" to "The gold goes back to where it started, and you stop thinking about it.",

        "earth/The beam" to "Imagine a beam of light reaching you from the centre of the galaxy. Any colour that comes is right.",
        "earth/Through you" to "Imagine the light flowing down through your body, as if you were a pipe it runs through.",
        "earth/Into the Earth" to "Send it into the ground, first to the place you chose, then to water, forests, animals and people.",
        "earth/The whole planet" to "Picture the whole Earth glowing and healthy, and listen for a moment.",
        "earth/Your part" to "Ask for one real thing you can do this week, and say it so that it is recorded.",

        "rainbow/Your star" to "Imagine a small star above your head, and tell it why you are here. It stands for the highest part of you.",
        "rainbow/Head to heart" to "The star makes a triangle each time: out in front of you, in at one point of the body, and back up. Three points here.",
        "rainbow/Belly to ground" to "The same, further down each time, ending at a second star below your feet.",
        "rainbow/The bridge" to "One large triangle through everything, turning on the way up, so that the thread of light grows wider.",
        "rainbow/The whirlwind" to "Imagine a white whirlwind that sweeps the space around you clean and disappears into the ground.",
        "rainbow/Listen" to "Ask what you need to know today, and say what comes.",

        "bridgeday/Settle" to "A minute to arrive. You do not need to go deep for this one.",
        "bridgeday/Your star" to "Turn to the star above your head and say why you are here.",
        "bridgeday/Down and up" to "Three large triangles. The star turns as it climbs, which is meant to widen the channel.",
        "bridgeday/The whirlwind" to "Sweeps away whatever came loose. Always end with it.",
        "bridgeday/Listen" to "One question, and the first answer.",

        "open/Open" to "About 15 minutes with almost no voice. Wait, and speak whenever something comes. Long gaps are normal.",

        "younger/Take in energy" to "Imagine a beam of white light coming down into you, and breathe it in. You also learn the switch: thumb pressed to finger.",
        "younger/Off the clock" to "Let go of the time and of your age. It should feel very still.",
        "younger/Meet the younger one" to "Imagine yourself at your strongest age. Look at them, then ask what you stopped doing.",
        "younger/Put it on" to "Imagine stepping into that body like a coat, and press the switch to remember it.",

        "notime/No time" to "The voice asks you to drop the idea of before and after. Stillness is the sign to look for.",
        "notime/Go there" to "Go to the moment you named and look around. Say what you see, who is there and what it tells you.",

        "edge/No time" to "A short stop in stillness on the way to the deepest level.",
        "edge/The bridge" to "Imagine a place where the world ends, and walk up to it. Say what it looks like.",
        "edge/Contact" to "Ask whether anyone is there, and who. You can say no, or end the session, at any time.",

        "exit/Expand" to "Imagine a second body of energy filling yours, then growing larger than it.",
        "exit/Vibration" to "Wait for buzzing or waves in the body, which many people report before leaving. It may not come.",
        "exit/Rope" to "Climb an imagined rope with imagined arms. Your real arms stay still.",
        "exit/Turn over" to "Imagine the second body rolling over inside the first. Slow and lazy works better than effort.",
        "exit/Float" to "Imagine rising off the bed, then going to the door.",
        "exit/Out" to "Ten mostly quiet minutes to explore, or to drift if you did not separate. Both are fine.",

        "walk/Set out" to "Start walking with your eyes open and keep in mind what you are looking for.",
        "walk/First pull" to "Go toward the first thing that catches your eye, then stop and describe it.",
        "walk/Words" to "Look for words around you, and pick the one that seems meant for you.",
        "walk/Turn" to "Let your feet choose the way, and notice anything that has come up more than once.",
        "walk/Close" to "Sum up the walk in one sentence.",

        "target/Tune" to "A short settling down. The picture has already been chosen.",
        "target/Perceive" to "Say colours, shapes and textures. Describe them without guessing what the thing is.",
        "target/Close" to "Open your eyes. Next you lock your description and choose from four pictures.",
    )
    fun of(p: Program, s: Stage): String? = own["${p.id}/${s.title}"] ?: if (Programs.all.any { it.id == p.id }) shared[s.title] else null

    val basics = listOf(
        "Do I need the tapes first?" to "You can begin without them. Learn Focus 10 and Learn Focus 12 show you the first steps in this app's own words. The tapes are the original course, led by Monroe himself, and they take their time. If you like what you find here, they are well worth having, and you can mix the two. The Tapes tab shows where to get them.",
        "Before you start" to "Choose a time when you will not be disturbed and are not already sleepy. Use headphones with left on the left ear, quiet enough that the voice is easy to hear. Lie on your back or sit back in a chair. Sit up if you tend to fall asleep.",
        "During" to "Follow the voice loosely. When it asks for something, take the first thing that comes, even if it seems made up. To say it, tap Speak what you receive, or use Go dark and tap anywhere on the black screen. Tap again when you are done.",
        "Is it real, or am I imagining it?" to "At the time you usually cannot tell, and you do not have to. Say it now and judge it later. What holds up, in the Journal, helps you check whether what you get is more than chance.",
        "If nothing happens" to "That is common, above all in the first sessions. Most people get faint thoughts or feelings, not films. Do the same journey a few times before you change to another.",
        "If you fall asleep" to "Also common, and harmless. Sit up next time, or go earlier in the day.",
        "If it feels strange" to "Heaviness, tingling, twitches and a feeling of floating are often reported. To stop, open your eyes and move your fingers, or tap End. If it frightens you, stop. Nothing is lost by leaving early.",
        "Afterwards" to "Write down what you got straight away, because it fades like a dream. Then get up, move and have some water before you drive or do anything that needs care.",
        "Where to begin" to "First look, which takes five minutes. Then Learn Focus 10 on a few different days, and Learn Focus 12. After that Ask and receive, with a small question you can check later. Then go down the list.",
        "What is known, and what is not" to "People do report strong experiences with sounds like these. Studies of whether the beat itself causes them are mixed, and nothing shows that sound or imagery cures illness, reverses ageing or gives knowledge you could not have. That is why the Journal has a page called What holds up.",
    )

    val about = listOf(
        "What it is" to "Sounds and spoken journeys for exploring altered states, and a journal and tests to judge what comes of it.",
        "Who made this" to "An independent project inspired by the Gateway material. It is not affiliated with or endorsed by the Monroe Institute, Monroe Products or Hemi-Sync, and contains none of their recordings or texts.",
        "Where the sounds come from" to "The app makes the tones and the background as they play. Many of the tone pairs were measured from the Gateway recordings. The journeys, timing and wording are this app's own. The voice is computer-made (Kokoro, Apache 2.0) and recorded in advance, so it never reads what you type.",
        "Typeface" to "Titles are set in Jost, by the Jost Project Authors, under the SIL Open Font License.",
        "Privacy" to "Nobody else sees your journal. We do not collect, send or analyse anything you write or record, and the app cannot go online: it has no internet permission. There is no account, no ads and no tracking. The averages in the Journal are worked out on this phone.",
        "When something can leave the phone" to "If you save or share a backup. If you share a Lab journey, which holds only its sounds, names and notes. If Android's own backup is on, which includes what you write but not your voice recordings. Nothing else.",
    )
}
