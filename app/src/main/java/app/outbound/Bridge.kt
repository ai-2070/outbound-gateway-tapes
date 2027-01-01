package app.outbound

/** Everything about the Rainbow Bridge, told from soul1.org in this app's own words. Its text, mantrams and pictures are copyrighted: never paste them here. */
object Bridge {
    val intro = listOf(
        "What it is" to "A channel of light that you build through the middle of your body, from a star above your head to a star below your feet. The idea is that your everyday self and your soul are already linked by a thin thread, and that you can turn the thread into a bridge.",
        "The soul, in this teaching" to "You have three layers in daily life: a body with its energy, feelings, and thoughts. Together they are the personality. The soul stands behind them, lasts longer than one life, and knows why you are here. It can hardly get through, because old fears, habits and borrowed ideas hang around you like fog.\n\nThe bridge gives it a clear way in. You ask, the soul does the work, and you help by paying attention. That is why every session begins by turning to the soul.",
    )

    val build = Term("bridge", "Rainbow Bridge", "", "",
        listOf("Say in your own words that you are more than your body, and ask the highest part of you to do the work.", "Imagine a bright star about 15 cm above your head.", "Send it out in front of you, down, and straight in to the centre of the head. Then bring it up to its place.", "Do the same for the throat, heart, top of the belly, below the navel, base of the spine, knees, soles, and a point 15 cm below the feet.", "Each time, come back up through all the points you have done.", "When all are linked, make one large triangle to the lowest point and let the star turn as it climbs. Repeat three to five times.", "Finish with the whirlwind."),
        figure = Figure.BRIDGE)
    val whirlwind = Term("whirlwind", "Spiritual whirlwind", "", "",
        listOf("Think of a point high above you, about 10 metres up.", "Ask the highest part of you for the whirlwind.", "See it spin down around you, clockwise, with its tip in the channel. South of the equator, the teachers say, it turns the other way.", "Let it gather whatever is loose and take it deep into the ground, where it disappears.", "Call another, for three to five minutes, until you feel clear."),
        daily = "It also works on its own: after work, in a crowd, or when someone else's mood has stuck to you.", figure = Figure.WHIRLWIND)

    val gains = listOf(
        "What its teachers promise" to "A lasting link with your soul, and clearer intuition. Fewer moods and worries picked up from others. Less pull from old patterns, which they call karma. More energy, slower ageing and better health. In the end, no more fear of death, because you know yourself as more than the body.",
        "What that rests on" to "On what they and a few clairvoyants saw in their students. Nobody has tested it from outside, and nothing shows that it slows ageing or prevents illness. Treat it as something to try, not as medicine.",
        "What you can check yourself" to "Whether you feel calmer and more centred after a few weeks. Whether other people's moods stick to you less. Whether your hunches get better, which What holds up in the Journal can show. Write down where you are now, before you begin.",
    )

    val plan = listOf(
        "Weeks 1 to 4: build" to "The full journey once a day, or as often as you can. If you only reach the heart at first, stop there, use the whirlwind, and go further next time.",
        "The next 6 to 8 weeks: widen" to "Daily bridge, once or twice a day. Each climb of the turning star is meant to widen the channel, up to about the width of a thumb. That is when the colours are said to appear.",
        "After that: clear" to "Make more climbs in one session, twelve or more, with the star shining out to the edge of the space around you. Always end with the whirlwind. The teachers speak of years for this part.",
    )

    /** What it has in common with the rest of the app: text, and the term it leads to. */
    val links = listOf(
        "Affirmation" to ("Monroe's opens with being more than your physical body and asks for help from the wise. The bridge opens with being the soul. It is nearly the same step." to "affirmation"),
        "REBAL" to ("Energy leaves the top of the head and comes back in at the feet. The bridge runs through the middle of the body, and the balloon goes around it. They fit together." to "rebal"),
        "Resonant Tuning" to ("Also moves energy between head and feet, with the breath. A good way to warm up." to "tuning"),
        "Energy Conversion Box" to ("The box puts your burdens aside for a while. The whirlwind is meant to take them away." to "box"),
        "Color Breathing" to ("Both use light and colour as tools. The bridge adds gold for protection and silver for calming emotions." to "colour"),
        "Intuition marker" to ("The bridge is meant to open the line. The marker helps you recognise who is speaking on it." to "intuition"),
        "Helpers and guides" to ("Some explorers call the wiser presence a guide, some call it their higher self. In this teaching it is your own soul." to "helpers"),
        "Leaving the body" to ("Monroe goes out to find what is more than the body. The bridge brings it in. They are two directions on the same road." to "leaving"),
    )
    const val ELSEWHERE = "Yoga has a central channel along the spine, called sushumna. Norse myth has Bifrost, the rainbow bridge between people and gods. Many cultures speak of a pillar or tree that joins earth and sky. That so many people drew the same picture is striking. It may point to something real, or to the way human minds and bodies are made."

    val questions = listOf(
        "Did Monroe know about it?" to "We have not found him mentioning it. The likeness between his affirmation and this one is real, but it does not tell us that one came from the other.",
        "Who made it?" to "Josephine and Norman Stevens, who worked with Alice Bailey and her school. They published it in the Rainbow Bridge books under the name Two Disciples. Bailey said that her books were dictated to her by a Tibetan teacher.",
        "Do I have to believe in it, or be religious?" to "No. The original speaks of Christ, masters and angels, and says that any tradition will do. This app leaves them out. Speak to whatever is highest for you.",
        "I do not see anything. Does it still work?" to "Knowing where the star is counts as much as seeing it. Many people only feel warmth, pressure or a tingle, or nothing at first.",
        "How do I know that it is built?" to "You cannot be sure. The teachers go by the number of days, or have a clairvoyant look, and some charge for that. You do not need to pay anyone. Go by what changes in your life.",
        "What if a place feels blocked?" to "Pass through it gently once more, then move on. Do not force it. If the same place stays tight or hurts, treat it as your body speaking, and see a doctor if it goes on.",
        "Can it go wrong?" to "The teachers warn against rushing. If you feel dizzy, pressured, sleepless or strange, stop for some days, walk, eat and see people. If you have had psychosis or mania, do not do this without a professional.",
        "Must it be Focus 12?" to "No. The original uses no sound at all. The tones are this app's addition, to make it easier to stay with the image. You can do it anywhere, in silence.",
        "Can I do it for someone else?" to "Build your own first. Then wish them well and leave it to them. This teaching also asks you to respect other people's choice.",
    )

    val terms = listOf(
        "Soul star" to "The bright point about 15 cm above the head. It is the soul's tool, and it moves when you think of it.",
        "Earth star" to "Its partner about 15 cm below the feet, where the channel is anchored.",
        "Central channel" to "The line of light between the two stars.",
        "Triangle" to "The path the star takes: out in front of you, in at a point, and back up.",
        "Antahkarana" to "The Sanskrit name for the bridge between the everyday mind and the higher one. Bailey's books call it the thread of consciousness.",
        "Invocation" to "Asking the soul to act. The answer that comes down is called evocation.",
        "Mantram" to "A set text spoken to turn towards the soul. The original has its own. Here you use your own words.",
        "Personality" to "Your body, feelings and everyday thoughts together.",
        "Etheric body" to "The body's energy, said to lie just under and around the physical one.",
        "Aura" to "The whole space of energy around you.",
        "Thought-forms, or patterns" to "Old thoughts and feelings that are said to stay in the aura and repeat themselves.",
        "Karma" to "What earlier actions and lives have left for you to work out.",
        "Spiritual whirlwind" to "The spinning funnel that sweeps loose patterns into the ground.",
        "Golden light" to "Asked down from the star and spread around you like a shell, for protection.",
        "Silver light" to "Asked down to form a belt around the upper belly, to steady strong emotion.",
        "Buddhic column" to "A standing whirlwind set up to clear a place, not a person. Meant for later, when your own channel is built.",
    )
}
