package app.outbound

/** [aim] says what a journey is for, [like] what it can be like. What to watch out for is the journey's own brief. */
class JourneyGuide(val aim: String, val like: String)

/** What a journey's page explains besides its stages, which are in [Notes]. Drawings are keyed by "journey/stage" or by stage. */
object JourneyGuides {
    private val guides = mapOf(
        "first" to JourneyGuide("To hear the beat, meet the voice and say one thing out loud, so that nothing is new when you start a real one.",
            "Mostly like lying down and listening. A word or a picture may pass by. That is already the thing the longer journeys work with."),
        "ten" to JourneyGuide("To learn the preparation and reach Focus 10, where the body sleeps and you stay awake. Everything else starts there.",
            "Like the moment before you fall asleep, only longer. Hands may feel huge or missing, and sounds may seem far away. The first time it may simply be restful."),
        "twelve" to JourneyGuide("To go from Focus 10 to Focus 12, where you are wider than your body and can ask and receive.",
            "The dark may seem to open up, or you may feel large, light or unusually clear. Colours and half pictures are common."),
        "signal" to JourneyGuide("To take one question in with you, and catch the answer before your thinking mind gets to it.",
            "Answers are often small and sideways: a door, a colour, half a sentence, a sudden certainty. They may make sense only hours later."),
        "open" to JourneyGuide("To receive without asking. You do not steer, and you find out what comes when there is no question.",
            "Long quiet stretches, with something short in between. It can feel like remembering a thing you never knew."),
        "intuition" to JourneyGuide("To learn how your own true knowing feels, so that you can tell it from hoping and fearing.",
            "Many people find the two sit in different places in the body. Yours may differ by warmth, weight or speed. Whatever you notice is your marker."),
        "pattern" to JourneyGuide("To set a change in your life by living it first in your mind, then letting it go.",
            "Like a daydream you step into until it feels ordinary. The more everyday the scene, the better it works as a picture."),
        "notime" to JourneyGuide("To leave the sense of before and after, and visit one moment as if it were happening now.",
            "Very still. Twenty minutes can feel like five. The moment may come as a place, a mood or a single detail such as a floor or a smell."),
        "edge" to JourneyGuide("To go to Monroe's deepest level in this app, the edge of the physical, and see whether anyone is there.",
            "It may be a shore, a bridge, a wall of light or only a feeling that something ends. Company may be a figure, a voice or a sense of not being alone."),
        "exit" to JourneyGuide("To leave the body: each stage is one of the ways people describe getting out.",
            "Buzzing, floating, or a limb that seems to move while it lies still. Full separation is rare and usually takes many tries."),
        "bodymap" to JourneyGuide("To look through your body one system at a time, find what needs attention and send energy there.",
            "Some places light up easily and others stay dim or blank. A dim place is an impression to note, not a finding."),
        "image" to JourneyGuide("To hold a change in a picture that moves, and give it one command.",
            "You may feel warmth or tingling where the gold goes. If you see nothing, think it through step by step. That counts."),
        "earth" to JourneyGuide("To let light pass through you and into the planet, then bring back one thing you can do yourself.",
            "People often describe feeling large, calm or moved. Places you did not choose may turn up. Say their names."),
        "younger" to JourneyGuide("To meet yourself at your strongest, and bring some of that energy back with you.",
            "Like meeting someone you had forgotten. What they say you stopped doing is often simple, and is the useful part."),
        "walk" to JourneyGuide("To use the same attention with your eyes open, and let the world answer.",
            "Ordinary things stand out: a word on a van, a bird, the same number twice. You decide afterwards what it was worth."),
        "target" to JourneyGuide("To describe a picture you cannot see, and then find out whether you were right.",
            "Short, plain impressions: round, wet, red, rough. They tend to come before the clever guesses."),
        "rainbow" to JourneyGuide("To build a thread of light from your body to your soul, point by point, and widen it into a channel.",
            "Points may feel warm, tight or like nothing at all. It is built up over weeks, so one session is only a layer."),
        "bridgeday" to JourneyGuide("To keep the channel open and clean in a few minutes a day.",
            "Quick and light. Some days you feel it, some days you only go through the motions. Both count."),
    )
    operator fun get(p: Program) = guides[p.id]

    private val figures = mapOf(
        "Drop in" to Figure.TEN, "Settle" to Figure.TEN, "Tune" to Figure.TEN, "Widen" to Figure.TWELVE, "Prepare" to Figure.BOX, "Count to 10" to Figure.TEN, "No time" to Figure.STILL, "Off the clock" to Figure.STILL,
        "ten/The box" to Figure.BOX, "ten/The hum" to Figure.BREATH, "ten/Let the body sleep" to Figure.SLEEP, "twelve/Count to 12" to Figure.TWELVE, "twelve/One question" to Figure.ANSWERS,
        "signal/Receive: image" to Figure.ANSWERS, "first/Receive" to Figure.ANSWERS, "open/Open" to Figure.RECEIVE,
        "intuition/A time you hoped" to Figure.COMPARE, "intuition/Listen" to Figure.RECEIVE,
        "pattern/See it" to Figure.PICTURE, "pattern/Feel it" to Figure.STEP_IN, "pattern/Release" to Figure.LET_GO,
        "notime/Go there" to Figure.MOMENTS,
        "edge/The bridge" to Figure.EDGE, "edge/Contact" to Figure.CONTACT,
        "exit/Expand" to Figure.EXPAND, "exit/Rope" to Figure.ROPE, "exit/Turn over" to Figure.TURN, "exit/Float" to Figure.FLOAT,
        "bodymap/White: outline" to Figure.MAP, "bodymap/Purple: repair" to Figure.REPAIR,
        "image/The movement" to Figure.GOLD, "image/The result" to Figure.MIST,
        "earth/The beam" to Figure.LIGHT_IN, "earth/Into the Earth" to Figure.EARTH,
        "younger/Take in energy" to Figure.LIGHT_IN, "younger/Put it on" to Figure.STEP_IN,
        "walk/First pull" to Figure.FOLLOW, "target/Perceive" to Figure.SEALED,
        "rainbow/Your star" to Figure.STAR, "rainbow/Head to heart" to Figure.TRIANGLES, "rainbow/The bridge" to Figure.CHANNEL, "rainbow/The whirlwind" to Figure.WHIRLWIND,
        "bridgeday/Your star" to Figure.STAR, "bridgeday/Down and up" to Figure.CHANNEL, "bridgeday/The whirlwind" to Figure.WHIRLWIND,
    )
    fun figure(p: Program, s: Stage): Figure? = if (p.id !in guides) null else figures["${p.id}/${s.title}"] ?: figures[s.title]

    private val levels = mapOf(Focus.F10 to "f10", Focus.F12 to "f12", Focus.F15 to "f15", Focus.F21 to "f21")
    /** The ideas a journey uses: its own first, then its Focus levels. */
    fun terms(p: Program): List<Term> = if (p.id !in guides) emptyList() else
        (Terms.all.filter { p.id in it.journeys && it.id !in levels.values } + p.stages.mapNotNull(Programs::focus).distinct().sorted().mapNotNull { l -> levels[l]?.let(Terms::get) })
}
