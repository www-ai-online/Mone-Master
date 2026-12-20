package com.example.fmsinhalakeyboard

data class GifItem(
    val id: String,
    val title: String,
    val category: String,
    val badgeEmoji: String,
    val caption: String,
    val accentColorHex: Long,
    val insertText: String,
    val searchQuery: String = title,
    val gifUrl: String? = null,
    val previewUrl: String? = null
)

data class GifCategory(
    val id: String,
    val name: String,
    val icon: String,
    val searchQuery: String,
    val items: List<GifItem>
)

/**
 * Catalog with 20 categories x 20 GIF items = 400 entries.
 * Supports online GIF lookup via searchQuery/gifUrl with local caching and animated GIF89a fallback.
 */
object GifCatalog {

    private fun buildItems(
        categoryId: String,
        categoryName: String,
        categoryQuery: String,
        accentHex: Long,
        entries: List<Triple<String, String, String>>
    ): List<GifItem> = entries.mapIndexed { idx, (emoji, title, caption) ->
        GifItem(
            id = "${categoryId}_${idx + 1}",
            title = title,
            category = categoryName,
            badgeEmoji = emoji,
            caption = caption,
            accentColorHex = accentHex,
            insertText = "$emoji $caption",
            searchQuery = if (title.any { it.code > 127 }) categoryQuery else "$title $categoryQuery"
        )
    }

    val categories: List<GifCategory> = listOf(
        GifCategory(
            id = "sinhala",
            name = "Sinhala",
            icon = "🇱🇰",
            searchQuery = "sri lanka celebration",
            items = buildItems(
                "sinhala", "Sinhala", "sri lanka celebration", 0xFF0F766E,
                listOf(
                    Triple("🙏", "ආයුබෝවන්", "ආයුබෝවන්!"),
                    Triple("👋", "කොහොමද", "කොහොමද ඔයාට?"),
                    Triple("😄", "සුපිරි", "සුපිරි වැඩක්!"),
                    Triple("👍", "එල", "එල මචං!"),
                    Triple("🔥", "පට්ට", "පට්ටයි!"),
                    Triple("❤️", "ස්තූතියි", "ගොඩක් ස්තූතියි!"),
                    Triple("😂", "හිනා", "හිනා ගියා මට!"),
                    Triple("🙏", "සමාවෙන්න", "සමාවෙන්න යාලු"),
                    Triple("🎉", "සුභ පැතුම්", "උණුසුම් සුභ පැතුම්!"),
                    Triple("🌅", "සුභ උදෑසනක්", "සුභ උදෑසනක්!"),
                    Triple("🌙", "සුභ රාත්‍රියක්", "සුභ රාත්‍රියක්!"),
                    Triple("☕", "තේ එකක්", "තේ එකක් බොමුද?"),
                    Triple("🍛", "බත් කෑවද", "කෑවද ඔයා?"),
                    Triple("🤝", "ඔබට ජය", "ඔබට ජය වේවා!"),
                    Triple("👏", "සාදු", "හරිම අගෙයි!"),
                    Triple("😎", "අපි හොඳින්", "අපි හොඳින් ඉන්නවා"),
                    Triple("🤗", "ආදරෙයි", "ගොඩක් ආදරෙයි!"),
                    Triple("🚗", "යමු", "අපි යමුද?"),
                    Triple("⌛", "ටිකක් ඉන්න", "ටිකක් ඉන්න එනවා"),
                    Triple("🫶", "සතුටුයි", "හරිම සතුටුයි!")
                )
            )
        ),
        GifCategory(
            id = "reactions",
            name = "Reactions",
            icon = "😮",
            searchQuery = "reaction emoji",
            items = buildItems(
                "reactions", "Reactions", "reaction emoji", 0xFF2563EB,
                listOf(
                    Triple("👍", "Thumbs Up", "Thumbs up!"),
                    Triple("👎", "Thumbs Down", "Nope!"),
                    Triple("🤯", "Mind Blown", "Mind blown!"),
                    Triple("😱", "Shocked", "OMG shocked!"),
                    Triple("👏", "Slow Clap", "Slow clap!"),
                    Triple("🤦", "Facepalm", "Facepalm..."),
                    Triple("🤷", "Shrug", "No idea!"),
                    Triple("👀", "Watching", "Watching closely!"),
                    Triple("🫡", "Salute", "Respect!"),
                    Triple("💯", "100%", "One hundred percent!"),
                    Triple("🔥", "Fire", "That is fire!"),
                    Triple("😬", "Awkward", "That's awkward..."),
                    Triple("🤭", "Oops", "Oops my bad!"),
                    Triple("🤨", "Suspicious", "Wait what?"),
                    Triple("🤩", "Impressed", "So impressed!"),
                    Triple("🫠", "Melting", "Melting right now"),
                    Triple("😭", "Dramatic", "So dramatic!"),
                    Triple("🙌", "Yes!", "Yes!!"),
                    Triple("👌", "Perfect", "Perfect!"),
                    Triple("✌️", "Peace", "Peace out!")
                )
            )
        ),
        GifCategory(
            id = "greetings",
            name = "Greetings",
            icon = "👋",
            searchQuery = "wave hello",
            items = buildItems(
                "greetings", "Greetings", "wave hello", 0xFF0891B2,
                listOf(
                    Triple("👋", "Hello", "Hello there!"),
                    Triple("🙋", "Hey", "Hey friend!"),
                    Triple("🌅", "Good Morning", "Good morning!"),
                    Triple("☀️", "Good Day", "Have a great day!"),
                    Triple("🌇", "Good Evening", "Good evening!"),
                    Triple("🌙", "Good Night", "Good night, sweet dreams!"),
                    Triple("🤗", "Welcome", "Welcome!"),
                    Triple("😊", "How Are You", "How are you doing?"),
                    Triple("🫡", "Good Bye", "Goodbye!"),
                    Triple("🫶", "See You", "See you soon!"),
                    Triple("🤝", "Nice to Meet", "Nice to meet you!"),
                    Triple("🎉", "Long Time", "Long time no see!"),
                    Triple("💐", "Take Care", "Take care!"),
                    Triple("☕", "Morning Vibe", "Rise and shine!"),
                    Triple("🌟", "Shine On", "Have a wonderful day!"),
                    Triple("🙌", "Sup", "What's up?"),
                    Triple("😄", "Hi Everyone", "Hi everyone!"),
                    Triple("🕊️", "Peace", "Peace and blessings!"),
                    Triple("💌", "Checking In", "Just checking in!"),
                    Triple("✨", "Best Wishes", "Best wishes to you!")
                )
            )
        ),
        GifCategory(
            id = "love",
            name = "Love",
            icon = "❤️",
            searchQuery = "heart love",
            items = buildItems(
                "love", "Love", "heart love", 0xFFE11D48,
                listOf(
                    Triple("❤️", "I Love You", "I love you!"),
                    Triple("😍", "Heart Eyes", "Totally adore you!"),
                    Triple("🥰", "So Sweet", "You're so sweet!"),
                    Triple("😘", "Kiss", "Sending kisses!"),
                    Triple("🤗", "Big Hug", "Sending a big hug!"),
                    Triple("💖", "Sparkle Heart", "You light up my day!"),
                    Triple("🌹", "Red Rose", "A rose for you!"),
                    Triple("💌", "Love Note", "Thinking of you!"),
                    Triple("🫶", "Heart Hands", "All my love!"),
                    Triple("💕", "Two Hearts", "Me and you!"),
                    Triple("🥺", "Miss You", "I miss you!"),
                    Triple("💘", "Cupid", "Straight to my heart!"),
                    Triple("💝", "Gift of Love", "Just for you!"),
                    Triple("🌸", "Soft Love", "So grateful for you!"),
                    Triple("✨", "Soulmate", "You're my favorite!"),
                    Triple("💋", "Blow Kiss", "Muah!"),
                    Triple("💞", "Forever", "Forever yours!"),
                    Triple("🧸", "Cuddle", "Cuddle time!"),
                    Triple("🌙", "Love & Moon", "To the moon and back!"),
                    Triple("❤️‍🔥", "Passionate", "Crazy about you!")
                )
            )
        ),
        GifCategory(
            id = "funny",
            name = "Funny",
            icon = "😂",
            searchQuery = "funny laugh",
            items = buildItems(
                "funny", "Funny", "funny laugh", 0xFFD97706,
                listOf(
                    Triple("😂", "ROFL", "Rolling on the floor laughing!"),
                    Triple("🤣", "Dead", "I can't stop laughing!"),
                    Triple("😆", "Haha", "Hahaha too funny!"),
                    Triple("🤡", "Clown Move", "Big clown energy!"),
                    Triple("😜", "Just Kidding", "Just kidding!"),
                    Triple("🤪", "Silly", "Going a little silly!"),
                    Triple("🙃", "Fine", "This is totally fine!"),
                    Triple("🫠", "Oops", "Well that escalated!"),
                    Triple("😹", "Cat Laugh", "Literally crying laughing!"),
                    Triple("🙈", "No Look", "I didn't see anything!"),
                    Triple("💀", "Skull", "I'm done haha!"),
                    Triple("🤓", "Actually", "Um actually..."),
                    Triple("🤭", "Giggle", "Hee hee!"),
                    Triple("🧐", "Wait a Sec", "Hold on a minute!"),
                    Triple("🐸", "Tea Sip", "Sipping tea quietly"),
                    Triple("🎭", "Drama", "Cue the drama!"),
                    Triple("🦆", "Quack", "Quack quack!"),
                    Triple("🙃", "Plot Twist", "Plot twist incoming!"),
                    Triple("😎", "Smooth", "Smooth operator!"),
                    Triple("💥", "Boom", "Boom roasted!")
                )
            )
        ),
        GifCategory(
            id = "angry",
            name = "Angry",
            icon = "😠",
            searchQuery = "angry fire",
            items = buildItems(
                "angry", "Angry", "angry fire", 0xFFDC2626,
                listOf(
                    Triple("😠", "Annoyed", "Seriously annoyed!"),
                    Triple("😡", "Furious", "So mad right now!"),
                    Triple("🤬", "Rant", "No words for this!"),
                    Triple("😤", "Huff", "Ughh!"),
                    Triple("💢", "Frustrated", "So frustrating!"),
                    Triple("🙄", "Eye Roll", "Major eye roll!"),
                    Triple("😒", "Unamused", "Not amused at all."),
                    Triple("😒", "Really?", "Are you serious?"),
                    Triple("🛑", "Stop", "Please stop!"),
                    Triple("🚫", "No Way", "Absolutely not!"),
                    Triple("⛈️", "Stormy", "Storm mode activated!"),
                    Triple("🔥", "Heated", "Getting heated!"),
                    Triple("😒", "Done", "I'm so done!"),
                    Triple("😠", "Why", "Why did that happen?"),
                    Triple("😑", "Blank Stare", "Staring blankly..."),
                    Triple("😤", "Deep Breath", "Taking a deep breath..."),
                    Triple("⚡", "Triggered", "Big yikes!"),
                    Triple("🤦", "Ugh", "Come on really?"),
                    Triple("🙅", "Denied", "Nope, not happening!"),
                    Triple("👊", "Ready", "Let's settle this!")
                )
            )
        ),
        GifCategory(
            id = "sorry",
            name = "Sorry",
            icon = "🙏",
            searchQuery = "sad rain",
            items = buildItems(
                "sorry", "Sorry", "sad rain", 0xFF7C3AED,
                listOf(
                    Triple("🙏", "So Sorry", "I'm so sorry!"),
                    Triple("😔", "My Bad", "My bad, forgive me!"),
                    Triple("🥺", "Please", "Please forgive me!"),
                    Triple("😥", "Oops Late", "Sorry I'm late!"),
                    Triple("🙇", "Deep Bow", "Deeply apologize!"),
                    Triple("💔", "Regret", "Didn't mean to hurt you"),
                    Triple("😓", "Mistake", "That was my mistake!"),
                    Triple("😭", "Felt Bad", "I feel terrible about it"),
                    Triple("🤍", "Peace?", "Can we make peace?"),
                    Triple("🫶", "Sorry Friend", "Sorry my friend!"),
                    Triple("😔", "Missed Call", "Sorry I missed your call!"),
                    Triple("📱", "Late Reply", "Sorry for the late reply!"),
                    Triple("🫣", "Forgot", "Oops I totally forgot!"),
                    Triple("🌧️", "Bad Day", "Sorry for the moody day"),
                    Triple("🤝", "Let's Fix", "Let me make it up to you"),
                    Triple("😅", "Awkward Sorry", "Haha sorry about that!"),
                    Triple("🙏", "Truly", "Truly sorry!"),
                    Triple("💐", "Peace Flower", "Sending peace flowers"),
                    Triple("😌", "No Excuses", "No excuses, my fault"),
                    Triple("✨", "Fresh Start", "Fresh start?")
                )
            )
        ),
        GifCategory(
            id = "thanks",
            name = "Thanks",
            icon = "💐",
            searchQuery = "thank you applause",
            items = buildItems(
                "thanks", "Thanks", "thank you applause", 0xFF059669,
                listOf(
                    Triple("🙏", "Thank You", "Thank you so much!"),
                    Triple("❤️", "Big Thanks", "Thanks from the heart!"),
                    Triple("😊", "Appreciate", "Really appreciate it!"),
                    Triple("🙌", "You Rock", "You're the best!"),
                    Triple("💐", "Gratitude", "Forever grateful!"),
                    Triple("🌟", "Lifesaver", "You're a lifesaver!"),
                    Triple("👏", "Amazing Help", "Thanks for the help!"),
                    Triple("🤝", "Cheers", "Cheers, appreciate you!"),
                    Triple("🫶", "Much Love", "Thanks a ton!"),
                    Triple("✨", "So Kind", "That was so kind!"),
                    Triple("🎁", "Bless You", "Bless you!"),
                    Triple("🥰", "Touched", "Truly touched, thank you!"),
                    Triple("👌", "Got It", "Got it, thanks!"),
                    Triple("☕", "Owe You", "I owe you a coffee!"),
                    Triple("🥳", "Best Team", "Thanks team!"),
                    Triple("💯", "Solid", "Solid help, thanks!"),
                    Triple("😄", "Happy Thanks", "Thanks a million!"),
                    Triple("🌈", "Made My Day", "You made my day!"),
                    Triple("🫡", "Salute You", "Salute to you!"),
                    Triple("🤗", "Warm Thanks", "Sending warm thanks!")
                )
            )
        ),
        GifCategory(
            id = "celebration",
            name = "Celebration",
            icon = "🎉",
            searchQuery = "fireworks celebration",
            items = buildItems(
                "celebration", "Celebration", "fireworks celebration", 0xFFDB2777,
                listOf(
                    Triple("🎉", "Party Time", "Party time!"),
                    Triple("🥳", "Woohoo", "Woohoo celebrate!"),
                    Triple("🎂", "Happy Bday", "Happy Birthday!"),
                    Triple("🎊", "Confetti", "Throw the confetti!"),
                    Triple("🥂", "Cheers", "Cheers to that!"),
                    Triple("🏆", "Champion", "You're a champion!"),
                    Triple("👏", "Congrats", "Congratulations!"),
                    Triple("🎈", "Balloons", "Big celebration!"),
                    Triple("🎁", "Surprise", "Surprise gift!"),
                    Triple("🌟", "You Did It", "You did it!"),
                    Triple("🥇", "First Place", "Number one!"),
                    Triple("🎆", "Fireworks", "Fireworks tonight!"),
                    Triple("✨", "Victory", "Sweet victory!"),
                    Triple("💃", "Dance Party", "Let's dance!"),
                    Triple("🍰", "Cake Slice", "Pass the cake!"),
                    Triple("🎶", "Turn It Up", "Turn up the music!"),
                    Triple("🙌", "Hooray", "Hooray!"),
                    Triple("🍾", "Pop Bottles", "Pop the celebration!"),
                    Triple("👑", "Royalty", "Crown moment!"),
                    Triple("🎊", "Best Day", "Best day ever!")
                )
            )
        ),
        GifCategory(
            id = "sports",
            name = "Sports",
            icon = "🏏",
            searchQuery = "cricket football sports",
            items = buildItems(
                "sports", "Sports", "cricket football sports", 0xFF16A34A,
                listOf(
                    Triple("🏏", "Six!", "What a six!"),
                    Triple("🏏", "Howzat!", "Howzat! Out!"),
                    Triple("⚽", "Goal!", "GOOOAL!"),
                    Triple("🏀", "Slam Dunk", "Slam dunk!"),
                    Triple("🏆", "Trophy", "Lifting the trophy!"),
                    Triple("🏃", "Sprint", "Running fast!"),
                    Triple("💪", "Gym Time", "Leg day today!"),
                    Triple("🥇", "Gold Medal", "Gold medal performance!"),
                    Triple("🎾", "Ace!", "Serving an ace!"),
                    Triple("🏐", "Spike", "Massive spike!"),
                    Triple("🏊", "Splash", "Dive in!"),
                    Triple("🚴", "Cycling", "Pedal hard!"),
                    Triple("🥊", "Knockout", "Knockout punch!"),
                    Triple("🎯", "Bullseye", "Bullseye!"),
                    Triple("🏋️", "Strong", "Getting stronger!"),
                    Triple("🤸", "Flip", "Clean flip!"),
                    Triple("⛳", "Hole in One", "Hole in one!"),
                    Triple("🏅", "Well Played", "Well played!"),
                    Triple("🔥", "On Fire", "Player on fire!"),
                    Triple("🙌", "Go Team", "Let's go team!")
                )
            )
        ),
        GifCategory(
            id = "animals",
            name = "Animals",
            icon = "🐶",
            searchQuery = "cute cat dog animal",
            items = buildItems(
                "animals", "Animals", "cute cat dog animal", 0xFFCA8A04,
                listOf(
                    Triple("🐶", "Good Boy", "Who's a good boy!"),
                    Triple("🐱", "Cute Cat", "Purrfect vibe!"),
                    Triple("🦁", "Lion Roar", "Big lion energy!"),
                    Triple("🐘", "Elephant", "Gentle giant!"),
                    Triple("🐼", "Panda Mood", "Sleepy panda mood!"),
                    Triple("🦊", "Clever Fox", "Sneaky clever!"),
                    Triple("🐰", "Hoppy", "Hopping happy!"),
                    Triple("🐻", "Bear Hug", "Big bear hug!"),
                    Triple("🦜", "Parrot", "Chatterbox!"),
                    Triple("🦚", "Peacock", "Showing off!"),
                    Triple("🦋", "Butterfly", "Light and free!"),
                    Triple("🐝", "Busy Bee", "Busy like a bee!"),
                    Triple("🐢", "Slow Down", "Slow and steady!"),
                    Triple("🐧", "Penguin", "Waddle waddle!"),
                    Triple("🐒", "Monkey", "Monkey business!"),
                    Triple("🐯", "Tiger", "Fierce mode!"),
                    Triple("🐬", "Dolphin", "Splashy fun!"),
                    Triple("🦉", "Night Owl", "Night owl awake!"),
                    Triple("🕊️", "Dove", "Peaceful vibes!"),
                    Triple("🦄", "Unicorn", "Pure magic!")
                )
            )
        ),
        GifCategory(
            id = "food",
            name = "Food",
            icon = "🍛",
            searchQuery = "food coffee tea",
            items = buildItems(
                "food", "Food", "food coffee tea", 0xFFEA580C,
                listOf(
                    Triple("🍛", "Rice & Curry", "Craving rice & curry!"),
                    Triple("☕", "Tea Time", "Tea time!"),
                    Triple("🍕", "Pizza!", "Pizza night!"),
                    Triple("🍔", "Burger", "Burger craving!"),
                    Triple("🍟", "Fries", "Pass the fries!"),
                    Triple("🍜", "Noodles", "Slurp time!"),
                    Triple("🍰", "Cake", "Sweet cake time!"),
                    Triple("🍦", "Ice Cream", "Ice cream mood!"),
                    Triple("🍩", "Donut", "Donut worry!"),
                    Triple("🥭", "Mango", "Sweet mango!"),
                    Triple("🥥", "Coconut", "Fresh coconut vibe!"),
                    Triple("🧋", "Boba", "Bubble tea run!"),
                    Triple("🍫", "Chocolate", "Need chocolate now!"),
                    Triple("🌮", "Taco", "Taco time!"),
                    Triple("🍳", "Breakfast", "Breakfast is ready!"),
                    Triple("😋", "Yummy", "So yummy!"),
                    Triple("🤤", "Hungry", "I'm starving!"),
                    Triple("🍿", "Popcorn", "Grabbing popcorn!"),
                    Triple("🥤", "Cold Drink", "Ice cold sip!"),
                    Triple("🍪", "Cookie", "Cookie break!")
                )
            )
        ),
        GifCategory(
            id = "work",
            name = "Work",
            icon = "💻",
            searchQuery = "computer typing animation",
            items = buildItems(
                "work", "Work", "computer typing animation", 0xFF475569,
                listOf(
                    Triple("💻", "Coding", "Deep in work!"),
                    Triple("☕", "Coffee First", "Coffee first please!"),
                    Triple("📝", "Taking Notes", "Noted!"),
                    Triple("📧", "Email Sent", "Sent it over!"),
                    Triple("📅", "Meeting", "In a meeting!"),
                    Triple("⏰", "Deadline", "Deadline mode!"),
                    Triple("✅", "Done!", "Task complete!"),
                    Triple("🚀", "Launched", "Just shipped it!"),
                    Triple("🧠", "Thinking", "Brainstorming..."),
                    Triple("📞", "On a Call", "On a call right now"),
                    Triple("⌛", "Working On It", "Working on it!"),
                    Triple("🎯", "Focused", "Locked in!"),
                    Triple("🤝", "Teamwork", "Great teamwork!"),
                    Triple("💡", "New Idea", "Lightbulb moment!"),
                    Triple("📊", "Reports", "Checking numbers"),
                    Triple("🗂️", "Organized", "All sorted!"),
                    Triple("😴", "Monday", "Monday blues..."),
                    Triple("🎉", "Friday!", "Happy Friday!"),
                    Triple("🏢", "At Office", "At the office"),
                    Triple("🏠", "WFH", "Working from home!")
                )
            )
        ),
        GifCategory(
            id = "moods",
            name = "Moods",
            icon = "🌈",
            searchQuery = "rainbow clouds animation",
            items = buildItems(
                "moods", "Moods", "rainbow clouds animation", 0xFF6366F1,
                listOf(
                    Triple("😊", "Happy", "Feeling happy!"),
                    Triple("😎", "Chillin", "Just chilling!"),
                    Triple("😴", "Sleepy", "Super sleepy..."),
                    Triple("😢", "Sad", "Feeling a bit down"),
                    Triple("😌", "Calm", "Calm and peaceful"),
                    Triple("🤩", "Excited", "So excited!"),
                    Triple("🤯", "Stressed", "Brain overloaded!"),
                    Triple("🥱", "Tired", "Long day today"),
                    Triple("🥰", "Bliss", "Pure bliss!"),
                    Triple("🤔", "Thoughtful", "Deep in thought"),
                    Triple("😬", "Nervous", "Little nervous!"),
                    Triple("💪", "Motivated", "Feeling motivated!"),
                    Triple("🌧️", "Gloomy", "Rainy mood today"),
                    Triple("☀️", "Sunny", "Bright sunny mood!"),
                    Triple("😶", "Speechless", "Literally speechless"),
                    Triple("🫠", "Over It", "Mentally clocked out"),
                    Triple("😜", "Playful", "Playful vibes!"),
                    Triple("🫶", "Grateful", "Feeling grateful"),
                    Triple("🔥", "Unstoppable", "Unstoppable today!"),
                    Triple("🌈", "Hopeful", "Good vibes ahead!")
                )
            )
        ),
        GifCategory(
            id = "dance",
            name = "Dance",
            icon = "💃",
            searchQuery = "dance animation",
            items = buildItems(
                "dance", "Dance", "dance animation", 0xFFC026D3,
                listOf(
                    Triple("💃", "Salsa", "Let's dance!"),
                    Triple("🕺", "Disco", "Disco moves!"),
                    Triple("🎶", "Groove", "Feeling the groove!"),
                    Triple("🥳", "Happy Dance", "Doing a happy dance!"),
                    Triple("🔥", "Smooth Move", "Clean dance moves!"),
                    Triple("🎉", "Baila", "Baila time!"),
                    Triple("👏", "Clap Beat", "Clap to the beat!"),
                    Triple("💫", "Spin", "Spin it around!"),
                    Triple("👯", "Squad Dance", "Dancing with friends!"),
                    Triple("🎧", "Drop Beat", "Wait for the drop!"),
                    Triple("😎", "Moonwalk", "Smooth moonwalk!"),
                    Triple("⚡", "Electric", "High energy dance!"),
                    Triple("🙌", "Hands Up", "Hands in the air!"),
                    Triple("🎵", "Vibe Check", "Vibing hard!"),
                    Triple("🌟", "Stage Star", "Center stage!"),
                    Triple("🥁", "Drumroll", "Dance drumroll!"),
                    Triple("🎊", "Night Out", "Friday dance night!"),
                    Triple("🤸", "Breakdance", "Breakdance mode!"),
                    Triple("✨", "Shimmer", "Shining on floor!"),
                    Triple("🔥", "Encore", "One more dance!")
                )
            )
        ),
        GifCategory(
            id = "music",
            name = "Music",
            icon = "🎧",
            searchQuery = "music notes animation",
            items = buildItems(
                "music", "Music", "music notes animation", 0xFF0EA5E9,
                listOf(
                    Triple("🎧", "Headphones", "Music on, world off"),
                    Triple("🎵", "Melody", "Such a good tune!"),
                    Triple("🎶", "Sing Along", "Singing my heart out!"),
                    Triple("🎤", "Karaoke", "Karaoke night!"),
                    Triple("🎸", "Guitar", "Rocking out!"),
                    Triple("🎹", "Piano", "Smooth keys!"),
                    Triple("🥁", "Drums", "Feel the rhythm!"),
                    Triple("🎺", "Horn", "Sound the horn!"),
                    Triple("📻", "Classic", "Old school classic!"),
                    Triple("💿", "On Repeat", "This song is on repeat!"),
                    Triple("🔊", "Volume Up", "Turn it all the way up!"),
                    Triple("🎼", "Compose", "Making magic!"),
                    Triple("🎷", "Jazz", "Smooth jazz vibes"),
                    Triple("🎻", "Violin", "Emotional strings"),
                    Triple("🎙️", "Studio", "In the studio!"),
                    Triple("🔥", "Banger", "Absolute banger!"),
                    Triple("🌙", "Late Vibes", "Late night playlist"),
                    Triple("🚗", "Road Jam", "Road trip jam!"),
                    Triple("✨", "Concert", "Live concert energy!"),
                    Triple("🎶", "Encore", "Play it again!")
                )
            )
        ),
        GifCategory(
            id = "travel",
            name = "Travel",
            icon = "✈️",
            searchQuery = "airplane train globe",
            items = buildItems(
                "travel", "Travel", "airplane train globe", 0xFF0284C7,
                listOf(
                    Triple("✈️", "Takeoff", "Ready for takeoff!"),
                    Triple("🚗", "Road Trip", "Road trip time!"),
                    Triple("🏖️", "Beach", "Beach vibes!"),
                    Triple("🏔️", "Mountains", "Mountain air!"),
                    Triple("🚂", "Train", "Scenic train ride!"),
                    Triple("🚌", "On the Bus", "On my way!"),
                    Triple("📸", "Sightseeing", "Capturing memories!"),
                    Triple("🧳", "Packed", "Bags are packed!"),
                    Triple("🗺️", "Adventure", "New adventure!"),
                    Triple("🌴", "Island", "Island paradise!"),
                    Triple("🌅", "Sunrise", "Chasing sunrises!"),
                    Triple("🌇", "Sunset", "Golden sunset!"),
                    Triple("🏕️", "Camping", "Camping under stars!"),
                    Triple("🛵", "Ride", "Out for a ride!"),
                    Triple("🏙️", "City Lights", "City exploration!"),
                    Triple("🚢", "Sailing", "Smooth sailing!"),
                    Triple("📍", "Arrived", "Just arrived!"),
                    Triple("⏳", "Almost There", "Almost there!"),
                    Triple("☕", "Stopover", "Quick café stop!"),
                    Triple("🌍", "Explore", "Explore the world!")
                )
            )
        ),
        GifCategory(
            id = "movies",
            name = "Movies",
            icon = "🎬",
            searchQuery = "cinema film reel",
            items = buildItems(
                "movies", "Movies", "cinema film reel", 0xFF334155,
                listOf(
                    Triple("🎬", "Action!", "Lights, camera, action!"),
                    Triple("🍿", "Movie Night", "Movie night!"),
                    Triple("🎭", "Plot Twist", "What a plot twist!"),
                    Triple("😱", "Horror", "Too scary!"),
                    Triple("😂", "Comedy", "Best comedy ever!"),
                    Triple("😢", "Tearjerker", "Not crying, you are!"),
                    Triple("🦸", "Hero Entry", "Epic hero entry!"),
                    Triple("👏", "Standing O", "10/10 masterpiece!"),
                    Triple("🎥", "Behind Scenes", "Classic scene!"),
                    Triple("📺", "Binge Watch", "Binge watching!"),
                    Triple("⏭️", "Next Ep", "One more episode!"),
                    Triple("💥", "Epic", "Pure cinema!"),
                    Triple("🕵️", "Mystery", "Who did it?"),
                    Triple("🚀", "Sci-Fi", "Out of this world!"),
                    Triple("🎞️", "Retro", "Old gold movie!"),
                    Triple("❤️", "Rom-Com", "Cute movie vibe!"),
                    Triple("🎟️", "Tickets", "Got the tickets!"),
                    Triple("⭐", "Five Stars", "Five stars!"),
                    Triple("🤫", "No Spoilers", "No spoilers please!"),
                    Triple("🎉", "Finale", "Grand finale!")
                )
            )
        ),
        GifCategory(
            id = "memes",
            name = "Memes",
            icon = "🐸",
            searchQuery = "rotating globe star animation",
            items = buildItems(
                "memes", "Memes", "rotating globe star animation", 0xFF65A30D,
                listOf(
                    Triple("🐸", "Sip Tea", "None of my business"),
                    Triple("🐶", "Fine Dog", "Everything is fine!"),
                    Triple("😏", "Big Brain", "Big brain move!"),
                    Triple("📈", "Stonks", "Stonks only up!"),
                    Triple("📉", "Not Stonks", "Not stonks today"),
                    Triple("🤡", "Wait What", "How did that happen?"),
                    Triple("👀", "Side Eye", "Bombastic side eye!"),
                    Triple("🧠", "Galaxy Brain", "Galaxy brain unlocked!"),
                    Triple("😭", "Me IRL", "Literally me IRL!"),
                    Triple("🤝", "Respect", "A person of culture!"),
                    Triple("🏃", "Run!", "Time to run!"),
                    Triple("💀", "Bro What", "Bro what did I read?"),
                    Triple("😎", "Deal With It", "Deal with it!"),
                    Triple("🤨", "Rock Brow", "Sus level 100!"),
                    Triple("🫡", "Yes Boss", "Understood boss!"),
                    Triple("😂", "Relatable", "Way too relatable!"),
                    Triple("🎭", "Same Energy", "Exact same energy!"),
                    Triple("🔥", "Peak", "Peak comedy!"),
                    Triple("🤷", "Classic", "Classic moment!"),
                    Triple("💯", "Facts", "Spitting facts!")
                )
            )
        ),
        GifCategory(
            id = "misc",
            name = "Misc",
            icon = "✨",
            searchQuery = "sparkle star animation",
            items = buildItems(
                "misc", "Misc", "sparkle star animation", 0xFF8B5CF6,
                listOf(
                    Triple("✨", "Magic", "Pure magic!"),
                    Triple("⚡", "Lightning", "So fast!"),
                    Triple("💡", "Bright Idea", "Great idea!"),
                    Triple("🔔", "Reminder", "Friendly reminder!"),
                    Triple("📌", "Pinned", "Keep this in mind!"),
                    Triple("🔒", "Secret", "Top secret!"),
                    Triple("🔑", "Key Point", "That's the key!"),
                    Triple("🎁", "Bonus", "Nice bonus!"),
                    Triple("🍀", "Good Luck", "Good luck!"),
                    Triple("🎲", "Random", "Rolling the dice!"),
                    Triple("🧩", "Solved", "Puzzle solved!"),
                    Triple("💎", "Gem", "Absolute gem!"),
                    Triple("🕰️", "Timing", "Perfect timing!"),
                    Triple("🌙", "Quiet Time", "Peaceful night!"),
                    Triple("☀️", "Fresh Day", "New day, new start!"),
                    Triple("🔋", "Charged", "Fully recharged!"),
                    Triple("🪫", "Low Battery", "Running low today..."),
                    Triple("🎯", "On Point", "Spot on!"),
                    Triple("🫶", "Kindness", "Spread kindness!"),
                    Triple("🚀", "To The Moon", "Let's gooo!")
                )
            )
        )
    )
}
