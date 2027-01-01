package app.outbound

/**
 * Built-in journeys. The stage structure follows what Monroe's Gateway material describes for each
 * Focus level. Tone pairs for Focus 10, 12, 15 and 21 were measured from the recordings. Stage order,
 * timing, prompts, the vibration, return and walk tones are this app's own.
 */
object Programs {
    /** A tone pair centred on [carrier], split so the ears differ by [beat] Hz. */
    private fun b(carrier: Float, beat: Float, gain: Float = 0.6f) = Layer(carrier - beat / 2, carrier + beat / 2, gain)

    // Measured from the Gateway recordings by spectral analysis (see docs/MEASUREMENTS.md).
    // Order matters only for display: the first pair is the one shown as "main".
    private val f10 = listOf(Layer(100f, 104f, 0.6f), Layer(298.5f, 302.5f, 0.6f), Layer(497f, 493.2f, 0.3f))
    private val f12 = listOf(
        Layer(252f, 248f, 0.35f), Layer(302f, 298f, 0.3f), Layer(100.75f, 99.25f, 0.6f),
        Layer(405f, 395f, 0.3f), Layer(505f, 495f, 0.3f), Layer(605f, 595f, 0.2f),
    )
    private val f15 = listOf(
        Layer(503.9f, 511.2f, 0.35f), Layer(606.6f, 599.3f, 0.35f), Layer(807.3f, 800f, 0.25f),
        Layer(175f, 179f, 0.5f), Layer(262f, 266f, 0.35f),
    )
    private val f21 = listOf(
        Layer(496.5f, 503.75f, 0.35f), Layer(626.5f, 633.75f, 0.35f), Layer(746.5f, 753.75f, 0.25f),
        Layer(198f, 202f, 0.45f), Layer(248f, 252f, 0.3f), Layer(99.25f, 100.75f, 0.5f),
    )
    private val f21deep = listOf(
        Layer(592f, 608f, 0.4f), Layer(747f, 763f, 0.3f), Layer(892f, 908f, 0.2f),
        Layer(198f, 202f, 0.5f), Layer(248f, 252f, 0.35f), Layer(298f, 302f, 0.25f),
    )
    /** Living Body Map: identical at all six points measured, from 5 to 32 minutes in. */
    private val bodyMapTones = listOf(
        Layer(202f, 198f, 0.5f), Layer(100.75f, 99.25f, 0.8f), Layer(252f, 248f, 0.25f), Layer(302f, 298f, 0.15f),
    )
    /** Energy Food, opening and closing minutes. */
    private val foodTones = listOf(Layer(399.1f, 395.6f, 0.5f), Layer(98.85f, 102.8f, 0.4f), Layer(498.6f, 502.35f, 0.25f))
    private val foodReturn = listOf(Layer(315.8f, 300.6f, 0.4f), Layer(491.8f, 507.1f, 0.35f), Layer(400f, 396.2f, 0.2f))
    private val back = listOf(b(140f, 10f, 0.5f), b(260f, 16f, 0.35f))

    private val vibration = listOf(b(90f, 4f, 0.75f), b(180f, 4f, 0.5f), b(270f, 6f, 0.25f))

    /** The level a stage's tones belong to, or null once the tones are the user's own. */
    fun focus(s: Stage): Focus? = when (s.layers) {
        f10, foodTones -> Focus.F10
        f12, bodyMapTones, vibration -> Focus.F12
        f15 -> Focus.F15
        f21, f21deep -> Focus.F21
        back, foodReturn -> Focus.AWAKE
        else -> if (walk.stages.any { it.layers == s.layers }) Focus.AWAKE else null
    }
    /** The deepest stage with [sound] behind it, held, to hear before beginning. */
    fun sample(p: Program, sound: Noise): Program {
        val s = p.stages.maxBy { focus(it)?.ordinal ?: 0 }
        return Program("sample", "Sample", stages = listOf(s.copy(seconds = 60, glide = 2, cues = emptyList(), sound = sound)), holdLast = true)
    }

    fun deepest(p: Program): Focus? = p.stages.mapNotNull(::focus).maxOrNull()

    private fun drop(seconds: Int = 240) = Stage(
        "Drop in", seconds, f10, 0.35f, 60, listOf(
            Cue(5, "Eyes closed. Let the body get heavy. You stay awake."),
            Cue(60, "The body can fall asleep now. It does not need you."),
            Cue(seconds - 60, "Body asleep. Mind awake. This is Focus 10."),
        )
    )

    /** The quick version of what [ten] teaches. Takes the place of "Drop in". */
    private fun prepare() = listOf(
        Stage("Prepare", 180, f10, 0.35f, 30, listOf(
            Cue(5, "Close your eyes. Put everything that could pull you away into your box. Close the lid, and leave it there."),
            Cue(45, "Breathe in slowly, up to your head. Breathe out with a long hum, down through your feet."),
            Cue(68, "Keep going. In, and hum."),
            Cue(115, "Breathe normally. Now tell yourself why you are here. I am more than this body."),
            Cue(140, "Say in your mind what you want from this session."),
        )),
        Stage("Count to 10", 180, f10, 0.35f, 10, listOf(
            Cue(5, "Let the whole body get heavy, from your feet up to your face. Let it sleep."),
            Cue(40, "I count to ten. With each number, the body sleeps deeper, and you stay awake."),
            Cue(54, "One. Two."), Cue(65, "Three. Four."), Cue(76, "Five. Six."), Cue(87, "Seven. Eight."), Cue(98, "Nine."),
            Cue(106, "Ten. This is Focus 10. Body asleep. Mind awake."),
            Cue(140, "Stay awake here, and let the body be."),
        )),
    )
    fun canPrepare(p: Program) = p !== exit && p.stages[0].title == "Drop in" && all.any { it === p }
    fun prepared(p: Program) = p.copy(stages = prepare() + p.stages.drop(1))

    /** Counts back to waking, [from] seconds into the stage. */
    private fun wake(from: Int, vararg before: Cue) = Stage("Return", from + 105, back, 0.15f, 25, before.toList() + listOf(
        Cue(from, "Now come back with me. I count from ten to one."),
        Cue(from + 10, "Ten. Nine. Eight. You feel the bed under you."),
        Cue(from + 25, "Seven. Six. Five. Feel your hands, and your feet."),
        Cue(from + 40, "Four. Three. Move your fingers."),
        Cue(from + 52, "Two. Take a deep breath."),
        Cue(from + 62, "One. Open your eyes. You are awake, and you feel good."),
        Cue(from + 80, "Write down what you noticed, while it is fresh."),
    ))

    private fun home(seconds: Int = 90) = Stage(
        "Return", seconds, back, 0.15f, 25, listOf(
            Cue(5, "Time to come back. Bring everything with you."),
            Cue(35, "Feel your hands. Feel the room."),
            Cue(seconds - 20, "Open your eyes. Record it now, before it fades."),
        )
    )

    val first = Program(
        "first", "First look",
        "Five minutes, to hear how it works.",
        listOf(
            Stage("Settle", 90, f10, 0.35f, 30, listOf(
                Cue(5, "Eyes closed. You will hear a slow pulse between your ears. Let the body get heavy."),
                Cue(50, "The body can rest. You stay awake."),
            )),
            Stage("Widen", 60, f12, 0.25f, 25, listOf(
                Cue(5, "Now imagine you are bigger than your body. Bigger than the room."),
            )),
            Stage("Receive", 80, f12, 0.2f, 10, listOf(
                Cue(5, "Ask silently: what should I notice today? Take the first thing that comes."),
                Cue(40, "Say it out loud, even if it seems like nothing."),
            )),
            home(70),
        ),
        brief = "A short version of what the longer journeys do. Five minutes is not enough to go deep, so do not expect to. Listen to the sound, meet the voice, and try speaking one thing. Learn Focus 10 comes next, and shows you how it is done.",
    )

    val ten = Program(
        "ten", "Learn Focus 10",
        "The voice shows you every step: the preparation, then mind awake, body asleep.",
        listOf(
            Stage("Arrive", 105, f10, 0.35f, 30, listOf(
                Cue(5, "Here you learn to reach Focus 10. That means the mind is awake, while the body is asleep."),
                Cue(24, "Lie on your back, or lean back in a chair. Uncross your legs. Close your eyes."),
                Cue(44, "The sound in your ears will help you. There is nothing you have to do with it."),
                Cue(58, "There are three things to do first. A box, a breath, and a reason. I will show you each one."),
                Cue(82, "You can stop at any time. Just open your eyes."),
            )),
            Stage("The box", 130, f10, 0.35f, 10, listOf(
                Cue(5, "Imagine a box with a heavy lid. Any box. What is it made of?"),
                Cue(28, "Everything that could pull you away goes in there. Your phone. Your plans. Something you still have to do."),
                Cue(60, "Put in one worry. You can have it back later, if you still want it."),
                Cue(85, "Is there anything else? Put it in."),
                Cue(106, "Now close the lid. Turn around, and leave it there."),
            )),
            Stage("The hum", 175, f10, 0.35f, 10, listOf(
                Cue(5, "Next, the breath. Breathe in slowly through the nose. Imagine fresh energy coming in, all the way up to your head."),
                Cue(26, "Breathe out through the mouth, with a long, low hum. Let what is old go down, and out through your feet."),
                Cue(50, "Again. Breathe in."),
                Cue(57, "And hum, until the air is gone."),
                Cue(74, "Keep going on your own. Feel where the hum moves in your body."),
                Cue(130, "One more, slowly."),
                Cue(150, "Now breathe normally. Let the hum go on in your mind, without a sound."),
            )),
            Stage("Your reason", 105, f10, 0.35f, 10, listOf(
                Cue(5, "Now tell yourself why you are here. Say it in your mind after me, or in your own words."),
                Cue(22, "I am more than this body."),
                Cue(34, "I want to find out what else I am."),
                Cue(47, "Only what is good for me may come."),
                Cue(62, "Now say what you want from this, in your own words."),
            )),
            Stage("Let the body sleep", 320, f10, 0.35f, 10, listOf(
                Cue(5, "Now we put the body to sleep, one part at a time. You only have to notice each part, then leave it."),
                Cue(24, "Your feet. Feel them. Now let them go. They are heavy, and they can sleep."),
                Cue(46, "Your lower legs, and your knees. Heavy. Asleep."),
                Cue(67, "Your thighs and your hips. Let them sink down."),
                Cue(89, "Your belly. It moves by itself. You do not need to help."),
                Cue(112, "Your chest, and your back. Loose. Asleep."),
                Cue(134, "Your hands. Every finger. Let them go."),
                Cue(156, "Your arms and shoulders. Heavy. Leave them where they are."),
                Cue(180, "Your neck, and your jaw. Let your teeth come apart."),
                Cue(204, "Your face. Your eyes. The skin of your forehead. All of it, asleep."),
                Cue(230, "If a place is still awake, breathe out into it, and leave it."),
                Cue(258, "The body does not need you now. It breathes on its own."),
                Cue(285, "And you are still here. Clear, and awake."),
            )),
            Stage("Count to 10", 175, f10, 0.35f, 10, listOf(
                Cue(5, "I count to ten. With each number, the body sleeps deeper, and you stay awake."),
                Cue(20, "One. Two."), Cue(32, "Three. Four."), Cue(44, "Five. Half way. The mind is clear."), Cue(58, "Six. Seven. The body is far away."), Cue(72, "Eight. Nine."),
                Cue(84, "Ten. This is Focus 10. Body asleep. Mind awake."),
                Cue(108, "It may feel heavy, or numb, or like floating. Or just very quiet. All of these are right."),
                Cue(138, "If nothing feels different, that is fine too. It gets clearer with practice."),
            )),
            Stage("Stay there", 210, f10, 0.3f, 10, listOf(
                Cue(5, "Stay here for a while, and look around. Do not move the body. Can you still tell where it ends?"),
                Cue(50, "Notice how quiet it is behind your eyes."),
                Cue(90, "If your mind wanders, think of the number ten. Then come back to the quiet."),
                Cue(135, "If you see or hear something, say it out loud. You can speak, and still stay here."),
                Cue(180, "Remember how this feels."),
            )),
            Stage("Your way back in", 100, f10, 0.3f, 10, listOf(
                Cue(5, "Now give this feeling a number, so that you can find it again. Ten."),
                Cue(28, "Next time, lie down, take one slow breath, and think of ten. Let this feeling come back."),
                Cue(52, "Try it now. One slow breath. Ten."),
                Cue(76, "Every time you practise, it gets easier."),
            )),
            wake(5),
        ),
        brief = "The preparation here is the one all Gateway work begins with, in this app's own words. Do this journey on several days, until the body gets heavy by itself. If you fall asleep, sit up a little next time. You cannot fail it: a few seconds of being heavy and awake is Focus 10.",
    )

    val twelve = Program(
        "twelve", "Learn Focus 12",
        "From Focus 10, grow wider than your body. This is where most journeys happen.",
        prepare() + listOf(
            Stage("Feel the edge", 150, f10, 0.3f, 10, listOf(
                Cue(5, "Now notice the edge of your body. The place where you stop, and the room begins."),
                Cue(40, "Is it sharp, or soft? Does it move when you breathe?"),
                Cue(75, "That edge belongs to the body. You are the one who notices it."),
                Cue(110, "Let it get soft, like mist."),
            )),
            Stage("Count to 12", 165, f12, 0.25f, 45, listOf(
                Cue(5, "We go on from ten. With each number, you get wider."),
                Cue(24, "Eleven. You reach past your skin. An arm's length, in every direction."),
                Cue(55, "You fill the whole room. Imagine the walls from the inside."),
                Cue(85, "Twelve. Past the walls. There is no edge any more. This is Focus 12."),
                Cue(125, "If you cannot feel it, pretend that you can. That is how it starts."),
            )),
            Stage("Into the dark", 240, f12, 0.2f, 10, listOf(
                Cue(5, "Look into the dark in front of your closed eyes. It has depth. Look further in."),
                Cue(50, "Colours may come, or shapes, or nothing at all. Do not hold on to them."),
                Cue(100, "You are awake, and wide. Notice how this is different from ten."),
                Cue(150, "If you drift off, think of the number twelve, and get wide again."),
                Cue(195, "Say out loud what it is like here."),
            )),
            Stage("One question", 180, f12, 0.2f, 10, listOf(
                Cue(5, "This is where you ask, and where you receive. Try it. What is good for me to know today?"),
                Cue(40, "Take the first thing that comes. A picture, a word, a feeling. Say it out loud."),
                Cue(95, "And what else?"),
                Cue(140, "Strange or ordinary, it does not matter. You can think about it later."),
            )),
            Stage("Your way back in", 120, f12, 0.2f, 10, listOf(
                Cue(5, "Now learn the way. Think of ten. Get smaller, until you are back inside your skin."),
                Cue(40, "Now think of twelve. Wide again."),
                Cue(70, "That is all you need. A number, and one slow breath."),
                Cue(95, "Remember how this feels."),
            )),
            wake(25, Cue(5, "Get smaller, until you fit inside your skin again.")),
        ),
        brief = "Do Learn Focus 10 first, until the heaviness is familiar. Wide is often a thought before it is a feeling, so do not wait for something dramatic.",
    )

    val signal = Program(
        "signal", "Ask and receive",
        "Bring one question. Say out loud whatever arrives.",
        listOf(
            drop(),
            Stage("Widen", 210, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
                Cue(100, "Now bring your question to mind. Ask it once, silently."),
                Cue(125, "Let it go. Do not work on it."),
            )),
            Stage("Receive: image", 180, f12, 0.2f, 10, listOf(
                Cue(5, "First, an image. Take the first one. Say it out loud."),
                Cue(100, "Look closer. What is around it?"),
            )),
            Stage("Receive: words", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Now a word, or a sentence. Do not choose it. Hear it. Say it out loud."),
                Cue(100, "Who is speaking?"),
            )),
            Stage("Receive: knowing", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Ask your question again."),
                Cue(45, "What do you already know about this? Say it."),
                Cue(130, "One last thing. What did you not ask, that you should have?"),
            )),
            home(),
        ),
        ask = "What do you want to ask?",
        brief = "You will be prompted three times: for an image, for words, then for whatever you simply know. Speak the first thing, even if it seems like nonsense. Sorting it out comes later.",
    )

    val open = Program(
        "open", "Open channel",
        "No question. Go in, stay open, and say whatever comes.",
        listOf(
            drop(),
            Stage("Widen", 150, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
                Cue(100, "You have no question today. There is nothing to look for."),
            )),
            Stage("Open", 900, f12, 0.18f, 10, listOf(
                Cue(5, "The channel is open. Whatever I need to know, I am ready to receive."),
                Cue(20, "When something comes, say it. Then let it go, and wait for the next."),
                Cue(480, "Still open."),
            )),
            home(),
        ),
        brief = "After the invitation the voice leaves you alone for about 15 minutes, apart from two words half way. Use Go dark, then tap anywhere when something comes: a word, a face, a feeling, a place. Tap again when you have said it. Nothing coming is a result too.",
    )

    val intuition = Program(
        "intuition", "Intuition",
        "Find the feeling that tells you something is true, and learn to call it.",
        listOf(
            drop(180),
            Stage("Widen", 120, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
            )),
            Stage("A time you knew", 210, f12, 0.2f, 10, listOf(
                Cue(5, "Go back to a time you simply knew, and you were right."),
                Cue(50, "Go to the exact moment it arrived. Before you had a reason."),
                Cue(100, "Where in the body is it? Say where."),
                Cue(150, "Is it warm or cool? Loud or quiet? Fast or still? Say it."),
            )),
            Stage("A time you hoped", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Now a time you were sure, and you were wrong. You wanted it, or you feared it."),
                Cue(60, "Where in the body is that one? Say where."),
                Cue(115, "Put the two side by side. What is the difference? Say it out loud."),
            )),
            Stage("What gets in the way", 240, f12, 0.2f, 10, listOf(
                Cue(5, "Ask. What stops me from hearing the first one?"),
                Cue(20, "Take what comes. A belief, a voice, a face. Say it."),
                Cue(110, "Where did you learn that?"),
                Cue(170, "You do not need it now. Set it down, and watch it get smaller."),
            )),
            Stage("Your signal", 150, f12, 0.2f, 10, listOf(
                Cue(5, "Bring back the first feeling. The true one. Let it fill the whole body."),
                Cue(50, "Give it one word. The first that comes. Say it."),
                Cue(85, "Say the word again, silently, and feel it answer."),
                Cue(120, "Once more. This is how you call it."),
            )),
            Stage("Listen", 300, f12, 0.18f, 10, listOf(
                Cue(5, "Say your word, and listen. When something comes, check it against the feeling. Then say it out loud."),
                Cue(180, "Is there one thing you already know, and have not admitted?"),
            )),
            home(),
        ),
        ask = "A time you just knew, and were right",
        brief = "Based on what Monroe's Wave V sets out to do, in this app's own words. You compare a real knowing with a wish or a fear, then pick a word that brings the real one back. Use the word in daily life, and log what it tells you as a prediction before you find out. That is how you learn whether your signal can be trusted.",
    )

    val pattern = Program(
        "pattern", "Pattern",
        "Set something new as if it is already real, then let it go.",
        listOf(
            drop(),
            Stage("Widen", 120, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
                Cue(75, "There is space here for something new."),
            )),
            Stage("See it", 210, f12, 0.2f, 10, listOf(
                Cue(5, "Now bring your pattern to mind. Say it to yourself, slowly."),
                Cue(45, "It has already happened. You are there now. Where are you?"),
                Cue(100, "Look closely. What is different? Say what you see."),
                Cue(155, "Who notices? What do they say to you?"),
            )),
            Stage("Feel it", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Step inside it. You are not watching any more. You are the one living it."),
                Cue(60, "How does the body feel, now that this is normal?"),
                Cue(115, "What do you do on an ordinary day here? Say one thing you do."),
            )),
            Stage("Set it", 150, f12, 0.2f, 10, listOf(
                Cue(5, "Say your pattern out loud, as something that is true today."),
                Cue(45, "Again, slower. Put the feeling into the words."),
                Cue(85, "Once more. Let every word be true."),
            )),
            Stage("Release", 120, f12, 0.18f, 10, listOf(
                Cue(5, "Gather it into one bright point. Everything you saw, everything you felt."),
                Cue(45, "Now let it go. Watch it leave, out past the edge of what you can see."),
                Cue(85, "It is done. You do not have to hold it."),
            )),
            home(),
        ),
        ask = "Your pattern, such as: I am strong, and I move every day",
        brief = "Monroe's word for setting a change in Focus 12 as if it had already happened. Write one pattern, in the present tense, saying what you want and not what you want gone. Make it clear enough that you can tell later whether it happened. Afterwards do the one thing you saw yourself doing. The Journal keeps your line and asks you about it on the date you choose.",
        pattern = true,
    )

    val noTime = Program(
        "notime", "Outside time",
        "Step off the clock and visit a moment that is not now.",
        listOf(
            drop(),
            Stage("Widen", 150, f12, 0.25f, 45, listOf(Cue(5, "Go wide. Past the body. Past the room. This is Focus 12."))),
            Stage("No time", 240, f15, 0.3f, 60, listOf(
                Cue(10, "Now let go of the clock. There is no before. There is no after. This is Focus 15."),
                Cue(150, "Every moment you have lived is here, side by side."),
            )),
            Stage("Go there", 420, f15, 0.22f, 10, listOf(
                Cue(5, "Think of the moment you want to visit. Now go to it."),
                Cue(50, "Look down. What are you standing on? Say it out loud."),
                Cue(130, "Who else is here?"),
                Cue(220, "What does this moment want you to know?"),
                Cue(330, "Take one thing back with you. Say what it is."),
            )),
            home(),
        ),
        ask = "Which moment, past or future?",
        brief = "Name a time and place. It can be one you remember, or one you could not know about. If it is a future moment, log what you saw as a prediction afterwards so you can check it.",
    )

    val edge = Program(
        "edge", "The edge",
        "Go to the boundary Monroe called 21, and see who meets you.",
        listOf(
            drop(210),
            Stage("Widen", 150, f12, 0.25f, 40, listOf(Cue(5, "Past the body. Past the room. This is Focus 12."))),
            Stage("No time", 180, f15, 0.28f, 45, listOf(Cue(5, "Past the clock. This is Focus 15."))),
            Stage("The bridge", 240, f21, 0.18f, 60, listOf(
                Cue(10, "Ahead is a place where this world stops. Walk toward it."),
                Cue(110, "You are at the edge. This is Focus 21. Say what you see."),
            )),
            Stage("Contact", 480, f21deep, 0.14f, 10, listOf(
                Cue(5, "Someone, or something, may be here. Ask it to come closer."),
                Cue(80, "Ask who it is. Say the answer out loud."),
                Cue(180, "If you brought a question, ask it now. Then wait for the answer."),
                Cue(290, "Ask for something you can check when you get back."),
                Cue(400, "Say goodbye. You can find this place again."),
            )),
            home(120),
        ),
        ask = "What will you ask whoever you meet?",
        brief = "The longest journey. Near the end you ask for something you can check. A name, a place, a fact you do not have. That is the part worth writing down.",
    )

    val exit = Program(
        "exit", "Exit",
        "Leave the body: expand, vibrate, climb, turn, rise. Works best after a few hours of sleep.",
        listOf(
            drop(360),
            Stage("Expand", 240, f12, 0.28f, 45, listOf(
                Cue(5, "Moving to Focus 12. Feel the edge of your body. There is a second body there, made of nothing but charge."),
                Cue(70, "Let it swell outward. An arm's length. Then the walls of the room."),
                Cue(160, "Move your attention out to its edge. Look back from there."),
            )),
            Stage("Vibration", 300, vibration, 0.3f, 40, listOf(
                Cue(5, "Listen for a buzz, a hum, or a wave in the body."),
                Cue(80, "If it comes, let it grow. Move it from your head to your feet. And back."),
                Cue(200, "It cannot hurt you. Stay with it."),
            )),
            Stage("Rope", 210, f12, 0.2f, 20, listOf(
                Cue(5, "There is a rope above your chest. Do not move your real arms. Reach with the others."),
                Cue(60, "Hand over hand. Feel the rope. Feel your weight change."),
                Cue(140, "Keep climbing."),
            )),
            Stage("Turn over", 240, f12, 0.2f, 20, listOf(
                Cue(5, "Let go of the rope. Turn the second body half way round, slowly, like a log in water. The physical one stays."),
                Cue(100, "Keep turning, until you face the bed."),
                Cue(180, "Do not try hard. Let it happen, or not."),
            )),
            Stage("Float", 210, f12, 0.2f, 10, listOf(
                Cue(5, "Now rise. Straight up. Lighter than the air."),
                Cue(100, "Go to the door. Do not look back at the body."),
            )),
            Stage("Out", 600, f12, 0.12f, 60, listOf(
                Cue(10, "Wherever you are, look at your hands. Then look around."),
                Cue(120, "Think of where you want to go. Let it pull you there."),
            )),
            home(120),
        ),
        ask = "Where will you go, or what will you do, once you are out?",
        brief = "Set a start delay of about 4½ to 6 hours and go to sleep with headphones in. The sounds begin while your body is still asleep, when people most often report leaving it. You may hear buzzing or be unable to move for a moment. That is sleep paralysis. It passes on its own, and moving a finger or toe ends it sooner.",
    )

    val bodyMap = Program(
        "bodymap", "Body map",
        "Scan the body one system at a time, then send energy where it is needed.",
        listOf(
            drop(180),
            Stage("White: outline", 120, bodyMapTones, 0.25f, 45, listOf(
                Cue(5, "Moving to Focus 12. Draw a white line around your whole body. This is your map."),
                Cue(70, "Step back from it. See it from outside, like a chart on a wall."),
            )),
            Stage("Red: blood", 120, bodyMapTones, 0.2f, 5, listOf(
                Cue(4, "Turn the line red. This is your blood. Follow it out from the heart, and back."),
                Cue(65, "Where is it slow, or dim? Say where."),
            )),
            Stage("Blue: nerves", 120, bodyMapTones, 0.2f, 5, listOf(
                Cue(4, "Blue. Your nerves. The brain, down the spine, out to the fingertips."),
                Cue(65, "Where does it flicker? Say where."),
            )),
            Stage("Yellow: glands", 120, bodyMapTones, 0.2f, 5, listOf(
                Cue(4, "Yellow. Your organs and glands. Throat, chest, belly."),
                Cue(65, "Which one wants attention? Say it."),
            )),
            Stage("Orange: muscle, bone", 120, bodyMapTones, 0.2f, 5, listOf(
                Cue(4, "Orange. Muscle and bone. Feet to skull."),
                Cue(65, "Where is it holding on? Say where."),
            )),
            Stage("Purple: repair", 420, bodyMapTones, 0.2f, 10, listOf(
                Cue(5, "Now gather energy in your hands, until they buzz. Its colour is purple."),
                Cue(60, "Send it to the first place that needs it."),
                Cue(150, "Stay there until the colour changes. What does that place say to you?"),
                Cue(250, "Go to the next place. Pour it in."),
                Cue(350, "Now the whole map, all colours at once. See it whole, and working."),
            )),
            home(),
        ),
        ask = "What needs repair?",
        brief = "Based on Monroe's Living Body Map, using the tones on that tape. Speak each place as you find it. This is for how you feel, alongside treatment and never instead of it. The places you name are impressions, not a diagnosis.",
        rate = "How much does it bother you?",
    )

    val image = Program(
        "image", "Living image",
        "Give a change a picture that moves: gold that rises, reaches every part, and leaves it new.",
        listOf(
            drop(180),
            Stage("Widen", 120, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
            )),
            Stage("The image", 150, f12, 0.2f, 10, listOf(
                Cue(5, "At the base of your spine there is a pool of liquid gold. If another image comes, use that one."),
                Cue(60, "How warm is it? How heavy? Say what you notice."),
                Cue(110, "This is your reserve. It has always been there."),
            )),
            Stage("The movement", 240, f12, 0.2f, 10, listOf(
                Cue(5, "Now it rises. Slowly, up the spine, one bone at a time."),
                Cue(70, "It reaches the head, and runs out along every nerve. Shoulders, hands, fingertips."),
                Cue(140, "Down through the chest, the belly, the legs. Bright, and fast."),
                Cue(200, "Now the skin. All of it, lit from inside."),
            )),
            Stage("The command", 240, f12, 0.2f, 10, listOf(
                Cue(5, "Wherever the gold touches, it carries one command. Bring yours to mind."),
                Cue(50, "Say it out loud, once, to the whole body."),
                Cue(100, "Take it to the place that needs it most. Say it there."),
                Cue(170, "Feel that place answer. What does it do?"),
            )),
            Stage("The result", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Breathe out. What is old leaves through the skin, like grey mist."),
                Cue(70, "Keep breathing it out, until the air runs clear."),
                Cue(120, "Only the gold is left. Look at yourself. What is different? Say it."),
            )),
            Stage("Seal", 105, f12, 0.18f, 10, listOf(
                Cue(5, "Let the gold sink back to the base of the spine. It stays there."),
                Cue(50, "Give your command once more."),
                Cue(65, "Now let it go."),
            )),
            home(),
        ),
        ask = "Your command, such as: my skin is calm and clear",
        brief = "Four steps: an image, a movement, a command, a result. Write the command as something already true. It can be about healing, age, looks or anything else you want to change. Imagery can change how you feel. Nothing shows it repairs or rebuilds the body, so keep any treatment going, and take a photo or a note today to compare on the date you choose.",
        pattern = true,
    )

    val earth = Program(
        "earth", "Light for the Earth",
        "Bring down a beam of light, let it pass through you, and give it to the planet.",
        listOf(
            drop(180),
            Stage("Widen", 120, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Past the room, past the sky. This is Focus 12."),
                Cue(70, "Below you is the Earth, turning. Look at it."),
            )),
            Stage("The beam", 180, f12, 0.2f, 10, listOf(
                Cue(5, "Far away, at the centre of the galaxy, there is a great light. Turn toward it."),
                Cue(55, "It sends one beam to you. What colour is it? Say it."),
                Cue(110, "It comes in through the top of your head. Gold, warm, and more than you can hold."),
            )),
            Stage("Through you", 150, f12, 0.2f, 10, listOf(
                Cue(5, "Let it run down through you. Head, heart, belly, feet."),
                Cue(70, "You do not make this light. You only let it pass."),
            )),
            Stage("Into the Earth", 330, f12, 0.2f, 10, listOf(
                Cue(5, "Now let it pour out of you, into the ground, down to the centre of the Earth."),
                Cue(60, "Send it first to one place. The one that needs it most."),
                Cue(130, "Watch what changes there. Say what you see."),
                Cue(210, "Now the water. Rivers, then oceans. Gold, moving through all of it."),
                Cue(275, "Now the forests, the animals, the people."),
            )),
            Stage("The whole planet", 180, f12, 0.18f, 10, listOf(
                Cue(5, "Step back. See the whole Earth, lit from inside. Whole, and well."),
                Cue(80, "Does it have something to say to you? Say what you hear."),
            )),
            Stage("Your part", 120, f12, 0.18f, 10, listOf(
                Cue(5, "Ask. What is one thing I can do for it, with my own hands, this week?"),
                Cue(40, "Take the first answer. Say it out loud."),
                Cue(85, "Let the beam go back to where it came from. Give thanks."),
            )),
            home(),
        ),
        ask = "Which place should get it first?",
        brief = "The beam is an image to hold, and it does not have to be gold or come from the centre of the galaxy. If another picture comes, follow it. Nothing shows that light sent this way changes the planet, so the last part asks what you can do for it yourself. Do that one thing.",
    )

    val younger = Program(
        "younger", "Younger",
        "Take in energy, step off the clock, and bring back the body you had.",
        listOf(
            Stage("Drop in", 180, foodTones, 0.3f, 60, listOf(
                Cue(5, "Eyes closed. Let the body get heavy. You stay awake."),
                Cue(120, "Body asleep. Mind awake. This is Focus 10."),
            )),
            Stage("Take in energy", 270, foodTones, 0.25f, 10, listOf(
                Cue(5, "High above you there is a white light. A beam of it comes down, in through the top of your head. Breathe it in."),
                Cue(60, "Let it fill the chest. Then the arms. Then the legs."),
                Cue(130, "Press your thumb and finger together. This is your switch. Each time you do it, this fills you."),
                Cue(210, "Let go. Breathe. Press again. Feel it come."),
            )),
            Stage("Widen", 90, f12, 0.25f, 30, listOf(
                Cue(5, "Now past the edges of the body. Wider than the room. This is Focus 12."),
            )),
            Stage("Off the clock", 180, f15, 0.28f, 60, listOf(
                Cue(10, "Now step off the clock. This is Focus 15. The body has an age. You do not."),
                Cue(110, "Every age you have been is here, side by side."),
            )),
            Stage("Meet the younger one", 240, f15, 0.2f, 10, listOf(
                Cue(5, "Find yourself at the age you were strongest."),
                Cue(50, "How do they stand? How do they breathe? Say it out loud."),
                Cue(140, "Ask them what you stopped doing. Say the answer."),
            )),
            Stage("Put it on", 240, bodyMapTones, 0.2f, 30, listOf(
                Cue(5, "Come back to Focus 12. Step into that body, like a coat. Skin, muscle, eyes, heart."),
                Cue(80, "Let every cell copy it."),
                Cue(160, "Press thumb and finger together. Fix it there."),
            )),
            Stage("Return", 120, foodReturn, 0.12f, 25, listOf(
                Cue(5, "Come back, and bring that body with you."),
                Cue(50, "Stretch. Move the way they moved."),
                Cue(100, "Open your eyes. Press the switch once more."),
            )),
        ),
        ask = "What age, or what do you want back?",
        brief = "Opens and closes with tones from Monroe's Energy Food tape. The age work is this app's own. It may change how alive you feel, and nothing shows it slows ageing itself. You also get a switch, thumb to finger, to try later when you are tired. Pay attention to what your younger self says you stopped doing.",
        rate = "How much energy do you have?",
    )

    val walk = Program(
        "walk", "Open-eyed walk",
        "On your feet, eyes open. Set an intention, then follow what stands out.",
        listOf(
            Stage("Set out", 150, listOf(b(180f, 10f, 0.4f)), 0.12f, 20, listOf(
                Cue(5, "Start walking. Nowhere in particular."),
                Cue(60, "Keep in mind what you are looking for."),
            )),
            Stage("First pull", 300, listOf(b(180f, 10f, 0.35f), b(300f, 7.5f, 0.2f)), 0.1f, 20, listOf(
                Cue(5, "Something will pull your attention. Go toward it."),
                Cue(150, "Stop. What is right in front of you? Record it."),
            )),
            Stage("Words", 300, listOf(b(190f, 10f, 0.35f), b(310f, 7.5f, 0.2f)), 0.1f, 20, listOf(
                Cue(5, "Now look for words. A sign, a shirt, something overheard."),
                Cue(180, "Which one was for you? Record it."),
            )),
            Stage("Turn", 300, listOf(b(200f, 11f, 0.35f), b(320f, 7.5f, 0.2f)), 0.1f, 20, listOf(
                Cue(5, "At the next turn, do not decide. Notice which way you already want to go."),
                Cue(200, "What has repeated since you started?"),
            )),
            Stage("Close", 120, listOf(b(200f, 14f, 0.35f)), 0.08f, 20, listOf(
                Cue(5, "Put it together. In one sentence, what did the walk say? Record it."),
            )),
        ),
        ask = "What are you looking for?",
        brief = "Use a park or a quiet path, at a volume where you can still hear everything around you. Not near traffic.",
    )

    val target = Program(
        "target", "Sealed picture",
        "A picture is locked before you start. Perceive it, then find it among four.",
        listOf(
            Stage("Tune", 150, f10, 0.3f, 30, listOf(
                Cue(5, "A picture is already chosen. It is sealed. Eyes closed."),
                Cue(80, "Let the body go quiet. This is Focus 10."),
            )),
            Stage("Perceive", 210, f12, 0.2f, 40, listOf(
                Cue(5, "This is Focus 12. Go to the picture. Say the first colour."),
                Cue(45, "The first shape."),
                Cue(85, "Is it natural, or made by people? Is it still, or moving?"),
                Cue(135, "What would it feel like to touch it?"),
                Cue(180, "Say anything else. Do not name it. Describe it."),
            )),
            Stage("Close", 30, back, 0.1f, 8, listOf(Cue(3, "Open your eyes."))),
        ),
        brief = "Describe colours, shapes and textures out loud. Avoid guessing what it is: naming things is where imagination takes over.",
        sealedTarget = true,
    )

    /** After the Rainbow Bridge technique of Josephine and Norman Stevens, in this app's own words. Not from Monroe. */
    val rainbow = Program(
        "rainbow", "Rainbow bridge",
        "Build a channel of light from above your head to below your feet, one point at a time.",
        listOf(
            drop(180),
            Stage("Widen", 90, f12, 0.25f, 45, listOf(
                Cue(5, "Move past the edges of your body. Further than the room. This is Focus 12."),
            )),
            Stage("Your star", 130, f12, 0.2f, 10, listOf(
                Cue(5, "A hand's width above your head there is a small, bright star. It has always been there."),
                Cue(40, "Say this to it, and mean it. I am more than this body. I am the light that lives in it."),
                Cue(65, "I ask the highest in me to do this work. Only what is good for me and for others may come."),
                Cue(100, "Watch the star. Does it answer? Say what you notice."),
            )),
            Stage("Head to heart", 190, f12, 0.2f, 10, listOf(
                Cue(5, "Send the star out in front of you, a little way down, and straight in to the centre of your head. Then up again to its place."),
                Cue(55, "Again. Out in front, down, and in at the throat. Then up through the head, and home. It leaves a thread of light."),
                Cue(105, "Out, down, and in at the heart. Up along the thread."),
                Cue(150, "If a place feels tight or dark, do not push. Go through it once more, gently."),
            )),
            Stage("Belly to ground", 270, f12, 0.2f, 10, listOf(
                Cue(5, "Out, down, and in at the top of the belly. Then up."),
                Cue(45, "Out, down, and in below the navel. Up."),
                Cue(85, "In at the base of the spine. Up through everything you have built."),
                Cue(125, "In at the knees, and up."),
                Cue(160, "In at the soles of the feet, and up."),
                Cue(200, "Last, a hand's width below your feet. A second star is waiting there. Touch it, and come all the way up."),
            )),
            Stage("The bridge", 180, f12, 0.18f, 10, listOf(
                Cue(5, "Now one large triangle. Out, down to the lower star, and in."),
                Cue(35, "Bring the star up slowly, turning as it climbs. The thread becomes a channel."),
                Cue(85, "Colours begin to move in it. Which one is strongest? Say it."),
                Cue(125, "Once more. Down to the ground, and up, turning."),
            )),
            Stage("The whirlwind", 150, f12, 0.25f, 10, listOf(
                Cue(5, "High above you, a white whirlwind starts to spin. Its tip comes down through the channel."),
                Cue(50, "It passes through the space around you and gathers everything that came loose."),
                Cue(95, "It carries all of it deep into the ground. Then it is gone. Call another if you need one."),
            )),
            Stage("Listen", 160, f12, 0.18f, 10, listOf(
                Cue(5, "The channel is open. Ask your star. What do I need to know today?"),
                Cue(45, "Say whatever comes down."),
                Cue(130, "Wish something good to everyone, and let the light settle."),
            )),
            home(),
        ),
        brief = "This one is not Monroe's. It follows the Rainbow Bridge technique, which its makers did every day for weeks, a little at a time. Do not force it. If you feel dizzy, pressured or unsettled, stop, open your eyes and press your feet on the floor. Everything about it is on the Rainbow Bridge page in Explore.",
    )

    val dailyBridge = Program(
        "bridgeday", "Daily bridge",
        "A few minutes to widen the bridge and clear yourself, once you have built it.",
        listOf(
            Stage("Settle", 60, f10, 0.3f, 10, listOf(
                Cue(5, "Eyes closed. Three slow breaths. Let the body go quiet."),
            )),
            Stage("Your star", 50, f12, 0.2f, 15, listOf(
                Cue(5, "Find the star above your head. I am more than this body. I ask the highest in me to do this work."),
            )),
            Stage("Down and up", 135, f12, 0.2f, 10, listOf(
                Cue(5, "Out in front of you, down to the star below your feet, and in. Then up slowly, turning."),
                Cue(45, "Again. Down, and up, turning. The channel gets a little wider."),
                Cue(85, "Once more. Let the light reach all the way to the edge of you."),
            )),
            Stage("The whirlwind", 60, f12, 0.25f, 10, listOf(
                Cue(5, "Call the whirlwind. Let it sweep down around you, and take what is loose into the ground."),
            )),
            Stage("Listen", 45, f12, 0.18f, 10, listOf(
                Cue(5, "What do I need today? Say the first thing that comes."),
            )),
            Stage("Return", 40, back, 0.15f, 15, listOf(
                Cue(5, "Feel your feet. Take a breath, and open your eyes."),
            )),
        ),
        brief = "Do Rainbow bridge a few times first, so that you know the way. This one is short enough for every day.",
    )

    class Group(val title: String, val note: String, val programs: List<Program>)

    /** Explore, in the order to play it: easiest first. */
    val groups = listOf(
        Group("Learn", "Do these first, in this order. If you already know Focus 10 and 12, skip them.", listOf(first, ten, twelve)),
        Group("Start here", "Work with Focus 12. The voice stays with you.", listOf(signal, bodyMap, intuition)),
        Group("Make a change", "Also Focus 12. You hold a picture of something new, then let it go.", listOf(pattern, image, earth)),
        Group("Then", "Longer silences, or on to Focus 15. You have to stay awake on your own.", listOf(open, younger, noTime)),
        Group("Rainbow bridge", "Not Monroe's, but close to it. Build a bridge of light to your soul. Focus 12, with the voice all the way.", listOf(rainbow, dailyBridge)),
        Group("Deep", "The hardest. Expect to need several tries.", listOf(edge, exit)),
        Group("Any time", "On your feet, no level to reach.", listOf(walk)),
    )
    val journeys = groups.flatMap { it.programs }
    val all = journeys + target

    fun blank(id: String) = Program(
        id, "New journey",
        stages = listOf(Stage("Stage 1", 600, listOf(Layer(198f, 202f, 0.6f)), 0.2f, 20, sound = Noise.WIND)),
    )
}

/** Pictures for sealed trials. Each trial shows one from each of four different groups. */
object Pictures {
    data class Picture(val id: String, val glyph: String, val name: String, val colour: Long)

    val groups = listOf(
        listOf(Picture("volcano", "🌋", "Volcano", 0xFF5A1F14), Picture("fire", "🔥", "Fire", 0xFF6B2A10), Picture("sun", "☀️", "Sun", 0xFF8A5A12), Picture("candle", "🕯️", "Candle", 0xFF3A2A18)),
        listOf(Picture("wave", "🌊", "Wave", 0xFF123A55), Picture("whale", "🐋", "Whale", 0xFF0F3048), Picture("snow", "❄️", "Snowflake", 0xFF2C4A5E), Picture("boat", "⛵", "Sailboat", 0xFF1E4F63)),
        listOf(Picture("tree", "🌳", "Tree", 0xFF1E3D22), Picture("cactus", "🌵", "Cactus", 0xFF4A4A20), Picture("mushroom", "🍄", "Mushroom", 0xFF33291E), Picture("flower", "🌻", "Sunflower", 0xFF34491C)),
        listOf(Picture("train", "🚂", "Steam train", 0xFF33302E), Picture("bridge", "🌉", "Bridge", 0xFF1D2340), Picture("wheel", "🎡", "Ferris wheel", 0xFF43314A), Picture("rocket", "🚀", "Rocket", 0xFF1A1C30)),
        listOf(Picture("eagle", "🦅", "Eagle", 0xFF4A3A2A), Picture("horse", "🐎", "Horse", 0xFF54402A), Picture("spider", "🕷️", "Spider", 0xFF2B2B2B), Picture("butterfly", "🦋", "Butterfly", 0xFF24385A)),
        listOf(Picture("key", "🗝️", "Old key", 0xFF3B3324), Picture("bell", "🔔", "Bell", 0xFF57431A), Picture("violin", "🎻", "Violin", 0xFF4A2318), Picture("clock", "🕰️", "Clock", 0xFF3F2C1E)),
        listOf(Picture("rainbow", "🌈", "Rainbow", 0xFF2A3F5A), Picture("tornado", "🌪️", "Tornado", 0xFF3A3F45), Picture("lightning", "⚡", "Lightning", 0xFF2B2A4A), Picture("comet", "☄️", "Comet", 0xFF15182E)),
        listOf(Picture("apple", "🍎", "Apple", 0xFF4A1E1E), Picture("melon", "🍉", "Watermelon", 0xFF1F4430), Picture("grapes", "🍇", "Grapes", 0xFF3A2450), Picture("bread", "🍞", "Bread", 0xFF5A4022)),
        listOf(Picture("castle", "🏰", "Castle", 0xFF37404F), Picture("island", "🏝️", "Desert island", 0xFF1F5560), Picture("tent", "⛺", "Tent", 0xFF2F4630), Picture("statue", "🗿", "Stone head", 0xFF3D3D3A)),
        listOf(Picture("crown", "👑", "Crown", 0xFF4F2040), Picture("umbrella", "☂️", "Umbrella", 0xFF2A3350), Picture("boot", "👢", "Boot", 0xFF4A3020), Picture("balloon", "🎈", "Balloon", 0xFF31506A)),
        listOf(Picture("turtle", "🐢", "Turtle", 0xFF2A4A35), Picture("snake", "🐍", "Snake", 0xFF4A4526), Picture("owl", "🦉", "Owl", 0xFF2E2A3A), Picture("elephant", "🐘", "Elephant", 0xFF45484F)),
        listOf(Picture("hammer", "🔨", "Hammer", 0xFF3A3A3F), Picture("anchor", "⚓", "Anchor", 0xFF1C3347), Picture("scissors", "✂️", "Scissors", 0xFF503038), Picture("telescope", "🔭", "Telescope", 0xFF1E2238)),
    )
    private val byId = groups.flatten().associateBy { it.id }
    operator fun get(id: String) = byId.getValue(id)
    fun has(id: String) = id in byId

    fun newTrial(rnd: java.util.Random = java.security.SecureRandom()): Trial {
        val options = groups.shuffled(rnd).take(4).map { it[rnd.nextInt(it.size)].id }
        return Trial(target = options[rnd.nextInt(4)], options = options)
    }
}

/** Probability of [hits] or more in [n] one-in-four guesses. */
fun chanceOfAtLeast(hits: Int, n: Int): Double {
    var term = Math.pow(0.75, n.toDouble())
    var below = 0.0
    for (k in 0 until hits) { below += term; term *= (n - k).toDouble() / (k + 1) / 3.0 }
    return (1 - below).coerceIn(0.0, 1.0)
}
