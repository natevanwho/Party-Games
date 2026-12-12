package com.example.data.catalog

import com.example.data.model.ContentPack
import com.example.data.model.GameMode
import com.example.data.model.PackTargetGame
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem

object BuiltInContentCatalog {

    val builtInPacks: List<ContentPack> = listOf(
        // ==================== WORDS MODE PACKS ====================
        ContentPack(
            id = "builtin_words_places",
            title = "Everyday Places",
            description = "Familiar spots around town, travel hubs, and hangout destinations.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wp1", "Everyday Places", "Grocery Store"),
                WordItem("wp2", "Everyday Places", "Airport"),
                WordItem("wp3", "Everyday Places", "Public Library"),
                WordItem("wp4", "Everyday Places", "Coffee Shop"),
                WordItem("wp5", "Everyday Places", "Bowling Alley"),
                WordItem("wp6", "Everyday Places", "Farmer's Market"),
                WordItem("wp7", "Everyday Places", "Movie Theater"),
                WordItem("wp8", "Everyday Places", "Laundromat"),
                WordItem("wp9", "Everyday Places", "Post Office"),
                WordItem("wp10", "Everyday Places", "Train Station"),
                WordItem("wp11", "Everyday Places", "Hardware Store"),
                WordItem("wp12", "Everyday Places", "Botanical Garden"),
                WordItem("wp13", "Everyday Places", "Bakery"),
                WordItem("wp14", "Everyday Places", "Ice Skating Rink"),
                WordItem("wp15", "Everyday Places", "Museum"),
                WordItem("wp16", "Everyday Places", "Dentist Office"),
                WordItem("wp17", "Everyday Places", "Car Wash"),
                WordItem("wp18", "Everyday Places", "Bookstore")
            )
        ),
        ContentPack(
            id = "builtin_words_food",
            title = "Kitchen & Snacks",
            description = "Tasty dishes, sweet treats, and classic kitchen staples.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wf1", "Kitchen & Snacks", "Sourdough Bread"),
                WordItem("wf2", "Kitchen & Snacks", "Avocado Toast"),
                WordItem("wf3", "Kitchen & Snacks", "Waffle Iron"),
                WordItem("wf4", "Kitchen & Snacks", "Sushi Roll"),
                WordItem("wf5", "Kitchen & Snacks", "Popcorn"),
                WordItem("wf6", "Kitchen & Snacks", "Cinnamon Roll"),
                WordItem("wf7", "Kitchen & Snacks", "Pancake Stack"),
                WordItem("wf8", "Kitchen & Snacks", "Ice Cream Cone"),
                WordItem("wf9", "Kitchen & Snacks", "Picnic Basket"),
                WordItem("wf10", "Kitchen & Snacks", "Grilled Cheese"),
                WordItem("wf11", "Kitchen & Snacks", "Taco Truck"),
                WordItem("wf12", "Kitchen & Snacks", "Soft Pretzel"),
                WordItem("wf13", "Kitchen & Snacks", "Ramen Bowl"),
                WordItem("wf14", "Kitchen & Snacks", "Lemonade Stand"),
                WordItem("wf15", "Kitchen & Snacks", "Espresso Machine"),
                WordItem("wf16", "Kitchen & Snacks", "Watermelon"),
                WordItem("wf17", "Kitchen & Snacks", "Chocolate Chip Cookie"),
                WordItem("wf18", "Kitchen & Snacks", "Blender")
            )
        ),
        ContentPack(
            id = "builtin_words_outdoors",
            title = "Nature & Outdoors",
            description = "Scenic landscapes, outdoor gear, and natural wonders.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wo1", "Nature & Outdoors", "Campfire"),
                WordItem("wo2", "Nature & Outdoors", "Waterfall"),
                WordItem("wo3", "Nature & Outdoors", "Lighthouse"),
                WordItem("wo4", "Nature & Outdoors", "Coral Reef"),
                WordItem("wo5", "Nature & Outdoors", "Sandcastle"),
                WordItem("wo6", "Nature & Outdoors", "Northern Lights"),
                WordItem("wo7", "Nature & Outdoors", "Hammock"),
                WordItem("wo8", "Nature & Outdoors", "Mountain Trail"),
                WordItem("wo9", "Nature & Outdoors", "Glacier"),
                WordItem("wo10", "Nature & Outdoors", "Treehouse"),
                WordItem("wo11", "Nature & Outdoors", "Tide Pool"),
                WordItem("wo12", "Nature & Outdoors", "Kayak"),
                WordItem("wo13", "Nature & Outdoors", "Meteor Shower"),
                WordItem("wo14", "Nature & Outdoors", "Pinecone"),
                WordItem("wo15", "Nature & Outdoors", "Canyon"),
                WordItem("wo16", "Nature & Outdoors", "Sunflower Field"),
                WordItem("wo17", "Nature & Outdoors", "Rainbow"),
                WordItem("wo18", "Nature & Outdoors", "Compass")
            )
        ),
        ContentPack(
            id = "builtin_words_hobbies",
            title = "Hobbies & Fun",
            description = "Creative pastimes, weekend games, and group activities.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wh1", "Hobbies & Fun", "Board Game Night"),
                WordItem("wh2", "Hobbies & Fun", "Origami"),
                WordItem("wh3", "Hobbies & Fun", "Gardening"),
                WordItem("wh4", "Hobbies & Fun", "Photography"),
                WordItem("wh5", "Hobbies & Fun", "Crossword Puzzle"),
                WordItem("wh6", "Hobbies & Fun", "Pottery Wheel"),
                WordItem("wh7", "Hobbies & Fun", "Jigsaw Puzzle"),
                WordItem("wh8", "Hobbies & Fun", "Roller Skating"),
                WordItem("wh9", "Hobbies & Fun", "Karaoke"),
                WordItem("wh10", "Hobbies & Fun", "Birdwatching"),
                WordItem("wh11", "Hobbies & Fun", "Sketchbook"),
                WordItem("wh12", "Hobbies & Fun", "Escape Room"),
                WordItem("wh13", "Hobbies & Fun", "Mini Golf"),
                WordItem("wh14", "Hobbies & Fun", "Road Trip"),
                WordItem("wh15", "Hobbies & Fun", "Trivia Night"),
                WordItem("wh16", "Hobbies & Fun", "Scrapbooking"),
                WordItem("wh17", "Hobbies & Fun", "Stargazing"),
                WordItem("wh18", "Hobbies & Fun", "Baking Bread")
            )
        ),
        ContentPack(
            id = "builtin_words_home",
            title = "Around the House",
            description = "Everyday household objects you recognize in a heartbeat.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wa1", "Around the House", "Alarm Clock"),
                WordItem("wa2", "Around the House", "Umbrella"),
                WordItem("wa3", "Around the House", "Bookshelf"),
                WordItem("wa4", "Around the House", "Ceiling Fan"),
                WordItem("wa5", "Around the House", "Doormat"),
                WordItem("wa6", "Around the House", "Suitcase"),
                WordItem("wa7", "Around the House", "Flashlight"),
                WordItem("wa8", "Around the House", "Beanbag Chair"),
                WordItem("wa9", "Around the House", "Thermostat"),
                WordItem("wa10", "Around the House", "Dishwasher"),
                WordItem("wa11", "Around the House", "Keychain"),
                WordItem("wa12", "Around the House", "Throw Blanket"),
                WordItem("wa13", "Around the House", "Laundry Basket"),
                WordItem("wa14", "Around the House", "Snow Globe"),
                WordItem("wa15", "Around the House", "Houseplant"),
                WordItem("wa16", "Around the House", "Toaster"),
                WordItem("wa17", "Around the House", "Wind Chime"),
                WordItem("wa18", "Around the House", "Backpack")
            )
        ),
        ContentPack(
            id = "builtin_words_holidays",
            title = "Holidays & Celebrations",
            description = "Festive traditions, seasonal favorites, and party classics for any gathering.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("whol1", "Holidays & Celebrations", "Gingerbread House"),
                WordItem("whol2", "Holidays & Celebrations", "Pumpkin Pie"),
                WordItem("whol3", "Holidays & Celebrations", "Birthday Candles"),
                WordItem("whol4", "Holidays & Celebrations", "Sparklers"),
                WordItem("whol5", "Holidays & Celebrations", "Ugly Sweater"),
                WordItem("whol6", "Holidays & Celebrations", "Snowman"),
                WordItem("whol7", "Holidays & Celebrations", "Jack-o'-Lantern"),
                WordItem("whol8", "Holidays & Celebrations", "Wrapping Paper"),
                WordItem("whol9", "Holidays & Celebrations", "Confetti Popper"),
                WordItem("whol10", "Holidays & Celebrations", "Hot Cocoa"),
                WordItem("whol11", "Holidays & Celebrations", "Parade Float"),
                WordItem("whol12", "Holidays & Celebrations", "Pinata"),
                WordItem("whol13", "Holidays & Celebrations", "Potluck Dish"),
                WordItem("whol14", "Holidays & Celebrations", "Stocking Stuffer"),
                WordItem("whol15", "Holidays & Celebrations", "Fireworks"),
                WordItem("whol16", "Holidays & Celebrations", "Photo Booth"),
                WordItem("whol17", "Holidays & Celebrations", "Apple Cider"),
                WordItem("whol18", "Holidays & Celebrations", "Greeting Card")
            )
        ),
        ContentPack(
            id = "builtin_words_movies",
            title = "Movies & Stars",
            description = "Iconic blockbuster movies, family classics, and household-name actors and actresses.",
            mode = GameMode.WORDS,
            wordItems = listOf(
                WordItem("wmov1", "Movies & Stars", "Toy Story"),
                WordItem("wmov2", "Movies & Stars", "Jurassic Park"),
                WordItem("wmov3", "Movies & Stars", "The Lion King"),
                WordItem("wmov4", "Movies & Stars", "Finding Nemo"),
                WordItem("wmov5", "Movies & Stars", "Home Alone"),
                WordItem("wmov6", "Movies & Stars", "Star Wars"),
                WordItem("wmov7", "Movies & Stars", "Harry Potter"),
                WordItem("wmov8", "Movies & Stars", "Ghostbusters"),
                WordItem("wmov9", "Movies & Stars", "Forrest Gump"),
                WordItem("wmov10", "Movies & Stars", "Tom Hanks"),
                WordItem("wmov11", "Movies & Stars", "Meryl Streep"),
                WordItem("wmov12", "Movies & Stars", "Robin Williams"),
                WordItem("wmov13", "Movies & Stars", "Will Smith"),
                WordItem("wmov14", "Movies & Stars", "Morgan Freeman"),
                WordItem("wmov15", "Movies & Stars", "Emma Stone"),
                WordItem("wmov16", "Movies & Stars", "Tom Cruise"),
                WordItem("wmov17", "Movies & Stars", "Harrison Ford"),
                WordItem("wmov18", "Movies & Stars", "Julie Andrews")
            )
        ),

        // ==================== QUESTIONS MODE PACKS ====================
        ContentPack(
            id = "builtin_q_food",
            title = "Food & Flavor",
            description = "Clean food prompts where one sneaky question sparks silly answers.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qf1",
                    category = "Food & Flavor",
                    mainQuestion = "What's your go-to snack to eat at a movie theater?",
                    imposterQuestion = "What snack makes way too much crunching noise during a quiet movie?"
                ),
                QuestionItem(
                    id = "qf2",
                    category = "Food & Flavor",
                    mainQuestion = "What's a breakfast food you could happily eat for dinner?",
                    imposterQuestion = "What's a food that makes the loudest crunch when you chew it?"
                ),
                QuestionItem(
                    id = "qf3",
                    category = "Food & Flavor",
                    mainQuestion = "What topping belongs on your ideal pizza?",
                    imposterQuestion = "What pizza topping do people argue about the most?"
                ),
                QuestionItem(
                    id = "qf4",
                    category = "Food & Flavor",
                    mainQuestion = "What's the best drink to order at a cozy café?",
                    imposterQuestion = "What café drink tastes great until you spill it on a white shirt?"
                ),
                QuestionItem(
                    id = "qf5",
                    category = "Food & Flavor",
                    mainQuestion = "What dessert would you bring to a neighborhood potluck?",
                    imposterQuestion = "What food is the hardest to eat neatly while walking?"
                ),
                QuestionItem(
                    id = "qf6",
                    category = "Food & Flavor",
                    mainQuestion = "What fruit tastes best on a hot summer afternoon?",
                    imposterQuestion = "What fruit would make the funniest bowling ball?"
                ),
                QuestionItem(
                    id = "qf7",
                    category = "Food & Flavor",
                    mainQuestion = "What condiment do you always keep in the fridge?",
                    imposterQuestion = "What sauce would you never want spilled on your shoes?"
                ),
                QuestionItem(
                    id = "qf8",
                    category = "Food & Flavor",
                    mainQuestion = "What crunchy topping makes a salad or bowl of soup way better?",
                    imposterQuestion = "What crunchy snack or topping always leaves crumbs everywhere?"
                ),
                QuestionItem(
                    id = "qf9",
                    category = "Food & Flavor",
                    mainQuestion = "What's your favorite kind of soup on a rainy day?",
                    imposterQuestion = "What soup do you usually only crave when you have a cold?"
                ),
                QuestionItem(
                    id = "qf10",
                    category = "Food & Flavor",
                    mainQuestion = "What snack always disappears first at a party?",
                    imposterQuestion = "What snack always gets stuck in your teeth?"
                ),
                QuestionItem(
                    id = "qf11",
                    category = "Food & Flavor",
                    mainQuestion = "What's a classic picnic food everyone enjoys?",
                    imposterQuestion = "What food would attract the most seagulls at the beach?"
                ),
                QuestionItem(
                    id = "qf12",
                    category = "Food & Flavor",
                    mainQuestion = "If you ran a food truck, what would you serve?",
                    imposterQuestion = "What takeout dish always feels way too messy to eat in the car?"
                ),
                QuestionItem(
                    id = "qf13",
                    category = "Food & Flavor",
                    mainQuestion = "What's a vegetable you actually enjoy eating?",
                    imposterQuestion = "What vegetable looks the funniest if you put googly eyes on it?"
                ),
                QuestionItem(
                    id = "qf14",
                    category = "Food & Flavor",
                    mainQuestion = "What's your favorite ice cream flavor?",
                    imposterQuestion = "What ice cream flavor sounds great until it melts into soup in 30 seconds?"
                ),
                QuestionItem(
                    id = "qf15",
                    category = "Food & Flavor",
                    mainQuestion = "What's a cozy warm drink you love sipping on a chilly evening?",
                    imposterQuestion = "What warm drink takes way too long to cool down before you burn your tongue?"
                ),
                QuestionItem(
                    id = "qf16",
                    category = "Food & Flavor",
                    mainQuestion = "What's the best thing to toast over a campfire?",
                    imposterQuestion = "What sweet treat tastes even better slightly crispy around the edges?"
                )
            )
        ),
        ContentPack(
            id = "builtin_q_daily",
            title = "Daily Life & Habits",
            description = "Relatable everyday routines with a playful twist for one player.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qd1",
                    category = "Daily Life",
                    mainQuestion = "What's the very first thing you do after waking up?",
                    imposterQuestion = "What morning habit do you always skip when you're running five minutes late?"
                ),
                QuestionItem(
                    id = "qd2",
                    category = "Daily Life",
                    mainQuestion = "What's a morning habit that instantly puts you in a better mood?",
                    imposterQuestion = "What's a morning mistake that makes almost anyone instantly grumpy?"
                ),
                QuestionItem(
                    id = "qd3",
                    category = "Daily Life",
                    mainQuestion = "What's something you always keep in your bag or backpack?",
                    imposterQuestion = "What's the weirdest thing you've found in a coat pocket?"
                ),
                QuestionItem(
                    id = "qd4",
                    category = "Daily Life",
                    mainQuestion = "What's something you always double-check right before leaving the house?",
                    imposterQuestion = "What random item have you accidentally walked out of the house holding?"
                ),
                QuestionItem(
                    id = "qd5",
                    category = "Daily Life",
                    mainQuestion = "What's your favorite way to relax on a Sunday afternoon?",
                    imposterQuestion = "What activity makes you feel tired just thinking about it?"
                ),
                QuestionItem(
                    id = "qd6",
                    category = "Daily Life",
                    mainQuestion = "What's your favorite pair of shoes to wear when running errands?",
                    imposterQuestion = "What footwear would be the absolute worst choice for hiking a muddy hill?"
                ),
                QuestionItem(
                    id = "qd7",
                    category = "Daily Life",
                    mainQuestion = "What app on your phone do you open the most?",
                    imposterQuestion = "What app on your phone do you ignore notifications from the most?"
                ),
                QuestionItem(
                    id = "qd8",
                    category = "Daily Life",
                    mainQuestion = "What's your favorite sound to hear in the morning?",
                    imposterQuestion = "What morning sound instantly wakes up the whole house?"
                ),
                QuestionItem(
                    id = "qd9",
                    category = "Daily Life",
                    mainQuestion = "What's something sitting on your desk or nightstand right now?",
                    imposterQuestion = "What everyday item always disappears the second you actually need it?"
                ),
                QuestionItem(
                    id = "qd10",
                    category = "Daily Life",
                    mainQuestion = "What's something you'd love to learn how to do this year?",
                    imposterQuestion = "What's a simple task you still have to look up instructions for?"
                ),
                QuestionItem(
                    id = "qd11",
                    category = "Daily Life",
                    mainQuestion = "What weather makes you happiest?",
                    imposterQuestion = "What weather ruins a good outdoor hairstyle the fastest?"
                ),
                QuestionItem(
                    id = "qd12",
                    category = "Daily Life",
                    mainQuestion = "What's a relaxing hobby you'd pick up with an extra free hour every day?",
                    imposterQuestion = "What hobby sounds super relaxing until you mess up one tiny step?"
                ),
                QuestionItem(
                    id = "qd13",
                    category = "Daily Life",
                    mainQuestion = "What's a small purchase under $10 that always brightens your day?",
                    imposterQuestion = "What's something ridiculously overpriced at an airport?"
                ),
                QuestionItem(
                    id = "qd14",
                    category = "Daily Life",
                    mainQuestion = "What store could you easily spend an entire hour browsing?",
                    imposterQuestion = "What store do you walk into for one item and always leave with five?"
                ),
                QuestionItem(
                    id = "qd15",
                    category = "Daily Life",
                    mainQuestion = "What's your favorite time of day?",
                    imposterQuestion = "When are you most likely to crave a midnight snack?"
                ),
                QuestionItem(
                    id = "qd16",
                    category = "Daily Life",
                    mainQuestion = "What color shows up the most in your wardrobe?",
                    imposterQuestion = "What color would you never paint your living room?"
                )
            )
        ),
        ContentPack(
            id = "builtin_q_travel",
            title = "Travel & Adventure",
            description = "Vacations, road trips, and bucket-list spots with sneaky detours.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qt1",
                    category = "Travel & Adventure",
                    mainQuestion = "What's one item you never forget to pack for a trip?",
                    imposterQuestion = "What's one item you'd grab first if you got stranded on a deserted island?"
                ),
                QuestionItem(
                    id = "qt2",
                    category = "Travel & Adventure",
                    mainQuestion = "Which city or country is at the top of your travel bucket list?",
                    imposterQuestion = "Which city or country looks gorgeous in photos even though the weather is wild?"
                ),
                QuestionItem(
                    id = "qt3",
                    category = "Travel & Adventure",
                    mainQuestion = "What's the best kind of snack to bring on a long road trip?",
                    imposterQuestion = "What's a terrible snack to eat while riding a roller coaster?"
                ),
                QuestionItem(
                    id = "qt4",
                    category = "Travel & Adventure",
                    mainQuestion = "What's the best thing to look at out the window on a scenic trip?",
                    imposterQuestion = "What funny roadside sight would you definitely point out to the whole car?"
                ),
                QuestionItem(
                    id = "qt5",
                    category = "Travel & Adventure",
                    mainQuestion = "What's your favorite souvenir to bring back from vacation?",
                    imposterQuestion = "What's something you accidentally end up collecting without meaning to?"
                ),
                QuestionItem(
                    id = "qt6",
                    category = "Travel & Adventure",
                    mainQuestion = "What's the best thing to listen to on a long car ride?",
                    imposterQuestion = "What kind of music or podcast would make the driver sleepy on a highway?"
                ),
                QuestionItem(
                    id = "qt7",
                    category = "Travel & Adventure",
                    mainQuestion = "What's your favorite mode of transportation when exploring a new city?",
                    imposterQuestion = "What vehicle would be the funniest way to arrive at a fancy wedding?"
                ),
                QuestionItem(
                    id = "qt8",
                    category = "Travel & Adventure",
                    mainQuestion = "What kind of vacation destination sounds best right now?",
                    imposterQuestion = "What kind of vacation spot sounds relaxing until everyone gets sunburned?"
                ),
                QuestionItem(
                    id = "qt9",
                    category = "Travel & Adventure",
                    mainQuestion = "What landmark would you love to see in person?",
                    imposterQuestion = "What famous place looks way smaller in real life than in photos?"
                ),
                QuestionItem(
                    id = "qt10",
                    category = "Travel & Adventure",
                    mainQuestion = "What outdoor spot feels the most peaceful in the morning?",
                    imposterQuestion = "What outdoor spot has the most mosquitoes right around sunset?"
                ),
                QuestionItem(
                    id = "qt11",
                    category = "Travel & Adventure",
                    mainQuestion = "What's the first thing you check when you walk into a hotel room?",
                    imposterQuestion = "What hotel room detail do you secretly inspect even when the room looks clean?"
                ),
                QuestionItem(
                    id = "qt12",
                    category = "Travel & Adventure",
                    mainQuestion = "If you could teleport anywhere for a quick weekend trip, where would you go?",
                    imposterQuestion = "What famous destination would be hilarious to visit in matching tourist outfits?"
                ),
                QuestionItem(
                    id = "qt13",
                    category = "Travel & Adventure",
                    mainQuestion = "What song belongs on every road trip playlist?",
                    imposterQuestion = "What song gets stuck in your head against your will?"
                ),
                QuestionItem(
                    id = "qt14",
                    category = "Travel & Adventure",
                    mainQuestion = "What comfort item from home do you secretly love bringing in your suitcase?",
                    imposterQuestion = "What random object does airport security probably see way too often?"
                ),
                QuestionItem(
                    id = "qt15",
                    category = "Travel & Adventure",
                    mainQuestion = "What outdoor activity do you enjoy most on a sunny weekend?",
                    imposterQuestion = "What outdoor activity looks effortless in videos until you try it yourself?"
                ),
                QuestionItem(
                    id = "qt16",
                    category = "Travel & Adventure",
                    mainQuestion = "What animal are you always most excited to see at a zoo or aquarium?",
                    imposterQuestion = "What animal at a zoo always looks like it's plotting something?"
                )
            )
        ),
        ContentPack(
            id = "builtin_q_imagination",
            title = "What If & Silly",
            description = "Lighthearted hypotheticals that create hilarious reveals.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qi1",
                    category = "What If",
                    mainQuestion = "If you could instantly master any musical instrument, which one?",
                    imposterQuestion = "What musical instrument sounds hilarious when a total beginner tries it?"
                ),
                QuestionItem(
                    id = "qi2",
                    category = "What If",
                    mainQuestion = "If you could talk to any animal, which species would you pick first?",
                    imposterQuestion = "Which animal would probably have the silliest attitude if it could talk?"
                ),
                QuestionItem(
                    id = "qi3",
                    category = "What If",
                    mainQuestion = "What helpful superpower would make everyday life easier?",
                    imposterQuestion = "What superpower sounds awesome until you realize it's mildly inconvenient?"
                ),
                QuestionItem(
                    id = "qi4",
                    category = "What If",
                    mainQuestion = "If you opened a cozy neighborhood shop, what would you sell?",
                    imposterQuestion = "What's something you'd probably buy on impulse at a yard sale?"
                ),
                QuestionItem(
                    id = "qi5",
                    category = "What If",
                    mainQuestion = "What fictional world from a book or movie would be fun to visit?",
                    imposterQuestion = "What movie setting would have terrible weather year-round?"
                ),
                QuestionItem(
                    id = "qi6",
                    category = "What If",
                    mainQuestion = "If your life had a theme song whenever you entered a room, what would it be?",
                    imposterQuestion = "What song is guaranteed to make everyone groan in a karaoke room?"
                ),
                QuestionItem(
                    id = "qi7",
                    category = "What If",
                    mainQuestion = "If you won a tiny trophy for an everyday skill, what would it say?",
                    imposterQuestion = "What's a useless talent you can accidentally do pretty well?"
                ),
                QuestionItem(
                    id = "qi8",
                    category = "What If",
                    mainQuestion = "If you could invent a silly new national holiday, what would it be called?",
                    imposterQuestion = "What fake holiday sounds completely believable if you put it on a calendar?"
                ),
                QuestionItem(
                    id = "qi9",
                    category = "What If",
                    mainQuestion = "If a friendly robot did one chore for you forever, which chore?",
                    imposterQuestion = "What simple chore are you weirdly picky about doing yourself?"
                ),
                QuestionItem(
                    id = "qi10",
                    category = "What If",
                    mainQuestion = "What game or pastime would keep everyone entertained in a cabin without Wi-Fi?",
                    imposterQuestion = "What game or activity always starts calm and ends with someone dramatic?"
                ),
                QuestionItem(
                    id = "qi11",
                    category = "What If",
                    mainQuestion = "If you could shrink one animal to pocket size as a pet, which one?",
                    imposterQuestion = "Which animal would be terrifying if it were the size of a school bus?"
                ),
                QuestionItem(
                    id = "qi12",
                    category = "What If",
                    mainQuestion = "What's a board game or party game you never get tired of playing?",
                    imposterQuestion = "What game always makes everyone argue over the rules?"
                ),
                QuestionItem(
                    id = "qi13",
                    category = "What If",
                    mainQuestion = "What costume or uniform would be surprisingly fun to wear to the grocery store?",
                    imposterQuestion = "What costume would be almost impossible to sit down in at a movie theater?"
                ),
                QuestionItem(
                    id = "qi14",
                    category = "What If",
                    mainQuestion = "What's the best thing to build with a giant pile of cardboard boxes?",
                    imposterQuestion = "What giant kid project looks way easier on TV than in real life?"
                ),
                QuestionItem(
                    id = "qi15",
                    category = "What If",
                    mainQuestion = "If you could rename one month of the year, which one?",
                    imposterQuestion = "Which month of the year always feels like it lasts twice as long as the others?"
                ),
                QuestionItem(
                    id = "qi16",
                    category = "What If",
                    mainQuestion = "If harmless snacks could fall from the sky like rain, what treat would you pick?",
                    imposterQuestion = "What bite-sized snack would make the funniest confetti at a party?"
                )
            )
        ),
        ContentPack(
            id = "builtin_q_popculture",
            title = "Games & Favorites",
            description = "Clean picks covering movies, music, sports, and classic favorites.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qp1",
                    category = "Games & Favorites",
                    mainQuestion = "What animated movie can you watch over and over again?",
                    imposterQuestion = "What cartoon character has the funniest voice?"
                ),
                QuestionItem(
                    id = "qp2",
                    category = "Games & Favorites",
                    mainQuestion = "What sport is the most fun to watch with friends?",
                    imposterQuestion = "What sport looks way harder than people think?"
                ),
                QuestionItem(
                    id = "qp3",
                    category = "Games & Favorites",
                    mainQuestion = "Who is a fictional hero you'd want on your trivia team?",
                    imposterQuestion = "Which cartoon villain always has the worst backup plan?"
                ),
                QuestionItem(
                    id = "qp4",
                    category = "Games & Favorites",
                    mainQuestion = "What's a classic childhood game you loved playing outside?",
                    imposterQuestion = "What playground game always led to someone claiming they weren't tagged?"
                ),
                QuestionItem(
                    id = "qp5",
                    category = "Games & Favorites",
                    mainQuestion = "What genre of music puts you in a good mood right away?",
                    imposterQuestion = "What kind of music do you usually hear inside an elevator?"
                ),
                QuestionItem(
                    id = "qp6",
                    category = "Games & Favorites",
                    mainQuestion = "What's your favorite season of the year?",
                    imposterQuestion = "Which season has the most unpredictable weather?"
                ),
                QuestionItem(
                    id = "qp7",
                    category = "Games & Favorites",
                    mainQuestion = "What board or card game are you secretly the most competitive at?",
                    imposterQuestion = "What board or card game always ends with someone debating the house rules?"
                ),
                QuestionItem(
                    id = "qp8",
                    category = "Games & Favorites",
                    mainQuestion = "What's a book or series you'd recommend to anyone?",
                    imposterQuestion = "What's the thickest book you've ever tried to carry in a backpack?"
                ),
                QuestionItem(
                    id = "qp9",
                    category = "Games & Favorites",
                    mainQuestion = "What classic arcade or video game could you play for hours?",
                    imposterQuestion = "What classic game looks super simple until you lose to a 7-year-old?"
                ),
                QuestionItem(
                    id = "qp10",
                    category = "Games & Favorites",
                    mainQuestion = "What hobby looks super relaxing to try on a weekend?",
                    imposterQuestion = "What hobby requires buying way too many supplies before you even start?"
                ),
                QuestionItem(
                    id = "qp11",
                    category = "Games & Favorites",
                    mainQuestion = "What's your favorite treat, ride, or game at a fair or carnival?",
                    imposterQuestion = "What part of a carnival always leaves you dizzy or sticky afterward?"
                ),
                QuestionItem(
                    id = "qp12",
                    category = "Games & Favorites",
                    mainQuestion = "What snack or drink feels mandatory for a great movie night?",
                    imposterQuestion = "What movie theater snack makes way too much noise during a quiet scene?"
                ),
                QuestionItem(
                    id = "qp13",
                    category = "Games & Favorites",
                    mainQuestion = "What's your favorite holiday tradition?",
                    imposterQuestion = "What holiday tradition sounds relaxing on paper but always ends up chaotic?"
                ),
                QuestionItem(
                    id = "qp14",
                    category = "Games & Favorites",
                    mainQuestion = "What animal mascot would fit our friend group best?",
                    imposterQuestion = "What animal always acts like it owns the entire neighborhood?"
                ),
                QuestionItem(
                    id = "qp15",
                    category = "Games & Favorites",
                    mainQuestion = "What's a fun rainy-day indoor activity?",
                    imposterQuestion = "What indoor activity usually ends with someone losing a tiny piece under the sofa?"
                ),
                QuestionItem(
                    id = "qp16",
                    category = "Games & Favorites",
                    mainQuestion = "If you could be a contestant on any game show, which one?",
                    imposterQuestion = "What game show looks way easier from the couch than under the studio lights?"
                )
            )
        ),
        ContentPack(
            id = "builtin_q_gettogethers",
            title = "Holidays & Get-Togethers",
            description = "Warm, silly prompts built for family dinners, holidays, and group hangouts.",
            mode = GameMode.QUESTIONS,
            questionItems = listOf(
                QuestionItem(
                    id = "qgt1",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What dish or treat do you look forward to most at a holiday dinner?",
                    imposterQuestion = "What leftover stays in the fridge way longer than anyone wants to admit?"
                ),
                QuestionItem(
                    id = "qgt2",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's the best gift you've ever received or given?",
                    imposterQuestion = "What household item would make the funniest gift wrapped in shiny paper?"
                ),
                QuestionItem(
                    id = "qgt3",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What holiday tradition do you hope never changes?",
                    imposterQuestion = "What family holiday tradition always takes way longer than planned?"
                ),
                QuestionItem(
                    id = "qgt4",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's a crowd-pleasing appetizer or finger food that always fits the table?",
                    imposterQuestion = "What food is nearly impossible to eat gracefully while standing and chatting?"
                ),
                QuestionItem(
                    id = "qgt5",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's your favorite seasonal drink when the weather gets chilly?",
                    imposterQuestion = "What drink spills the easiest when everyone is laughing at the table?"
                ),
                QuestionItem(
                    id = "qgt6",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What classic song gets everyone humming at a family gathering?",
                    imposterQuestion = "What catchy song gets stuck in everyone's head for three days after a party?"
                ),
                QuestionItem(
                    id = "qgt7",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What board or card game always comes out after dinner?",
                    imposterQuestion = "What board or card game always causes a friendly debate about the rules?"
                ),
                QuestionItem(
                    id = "qgt8",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's your favorite seasonal decoration to put up around the house?",
                    imposterQuestion = "What storage bin item always ends up tangled in a giant knot by next year?"
                ),
                QuestionItem(
                    id = "qgt9",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What pie or dessert disappears the fastest at a party?",
                    imposterQuestion = "What vegetable side dish always has plenty of leftovers?"
                ),
                QuestionItem(
                    id = "qgt10",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's the coziest way to spend a winter snow day or long weekend?",
                    imposterQuestion = "What weekend activity sounds super cozy until everybody gets restless halfway through?"
                ),
                QuestionItem(
                    id = "qgt11",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What themed costume party would be fun to host?",
                    imposterQuestion = "What costume idea sounds hilarious until you realize nobody can sit down in it?"
                ),
                QuestionItem(
                    id = "qgt12",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's a classic kitchen tool or serving dish every host hunts for before dinner?",
                    imposterQuestion = "What random kitchen gadget sits in a drawer and gets used once a year?"
                ),
                QuestionItem(
                    id = "qgt13",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's your favorite outdoor game to play at a summer cookout?",
                    imposterQuestion = "What backyard game always ends with someone launching a ball into the bushes?"
                ),
                QuestionItem(
                    id = "qgt14",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's something thoughtful you love bringing when visiting someone's home?",
                    imposterQuestion = "What item do guests almost always leave behind by accident?"
                ),
                QuestionItem(
                    id = "qgt15",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's a movie the whole group can agree on watching together?",
                    imposterQuestion = "What movie spoiler does somehow everybody already know?"
                ),
                QuestionItem(
                    id = "qgt16",
                    category = "Holidays & Get-Togethers",
                    mainQuestion = "What's a fun tradition or goodbye routine when friends start heading home?",
                    imposterQuestion = "What's the funniest excuse someone uses to grab one last plate of leftovers?"
                )
            )
        ),

        // ==================== JUST ONE DEDICATED WORD PACKS ====================
        ContentPack(
            id = "builtin_justone_inventions",
            title = "Objects & Gadgets",
            description = "Classic single-word inventions and objects tuned for Just One.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("jo1", "Objects & Gadgets", "Telescope"),
                WordItem("jo2", "Objects & Gadgets", "Anchor"),
                WordItem("jo3", "Objects & Gadgets", "Accordion"),
                WordItem("jo4", "Objects & Gadgets", "Binoculars"),
                WordItem("jo5", "Objects & Gadgets", "Microscope"),
                WordItem("jo6", "Objects & Gadgets", "Parachute"),
                WordItem("jo7", "Objects & Gadgets", "Submarine"),
                WordItem("jo8", "Objects & Gadgets", "Trampoline"),
                WordItem("jo9", "Objects & Gadgets", "Typewriter"),
                WordItem("jo10", "Objects & Gadgets", "Boomerang"),
                WordItem("jo11", "Objects & Gadgets", "Chandelier"),
                WordItem("jo12", "Objects & Gadgets", "Hourglass"),
                WordItem("jo13", "Objects & Gadgets", "Kaleidoscope"),
                WordItem("jo14", "Objects & Gadgets", "Magnet"),
                WordItem("jo15", "Objects & Gadgets", "Stethoscope"),
                WordItem("jo16", "Objects & Gadgets", "Megaphone"),
                WordItem("jo17", "Objects & Gadgets", "Helicopter"),
                WordItem("jo18", "Objects & Gadgets", "Thermos")
            )
        ),
        ContentPack(
            id = "builtin_justone_animals",
            title = "Animals & Wildlife",
            description = "Distinctive creatures and wildlife ideal for one-word clues.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("ja1", "Animals & Wildlife", "Penguin"),
                WordItem("ja2", "Animals & Wildlife", "Octopus"),
                WordItem("ja3", "Animals & Wildlife", "Flamingo"),
                WordItem("ja4", "Animals & Wildlife", "Hedgehog"),
                WordItem("ja5", "Animals & Wildlife", "Chameleon"),
                WordItem("ja6", "Animals & Wildlife", "Kangaroo"),
                WordItem("ja7", "Animals & Wildlife", "Dolphin"),
                WordItem("ja8", "Animals & Wildlife", "Peacock"),
                WordItem("ja9", "Animals & Wildlife", "Platypus"),
                WordItem("ja10", "Animals & Wildlife", "Squirrel"),
                WordItem("ja11", "Animals & Wildlife", "Jellyfish"),
                WordItem("ja12", "Animals & Wildlife", "Pelican"),
                WordItem("ja13", "Animals & Wildlife", "Firefly"),
                WordItem("ja14", "Animals & Wildlife", "Lobster"),
                WordItem("ja15", "Animals & Wildlife", "Sloth"),
                WordItem("ja16", "Animals & Wildlife", "Cheetah"),
                WordItem("ja17", "Animals & Wildlife", "Porcupine"),
                WordItem("ja18", "Animals & Wildlife", "Giraffe")
            )
        ),
        ContentPack(
            id = "builtin_justone_world",
            title = "Landmarks & Worlds",
            description = "Memorable places, biomes, and landmarks separate from Imposter.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("jw1", "Landmarks & Worlds", "Volcano"),
                WordItem("jw2", "Landmarks & Worlds", "Pyramid"),
                WordItem("jw3", "Landmarks & Worlds", "Castle"),
                WordItem("jw4", "Landmarks & Worlds", "Skyscraper"),
                WordItem("jw5", "Landmarks & Worlds", "Aquarium"),
                WordItem("jw6", "Landmarks & Worlds", "Greenhouse"),
                WordItem("jw7", "Landmarks & Worlds", "Cathedral"),
                WordItem("jw8", "Landmarks & Worlds", "Dungeon"),
                WordItem("jw9", "Landmarks & Worlds", "Oasis"),
                WordItem("jw10", "Landmarks & Worlds", "Island"),
                WordItem("jw11", "Landmarks & Worlds", "Stadium"),
                WordItem("jw12", "Landmarks & Worlds", "Vineyard"),
                WordItem("jw13", "Landmarks & Worlds", "Harbor"),
                WordItem("jw14", "Landmarks & Worlds", "Maze"),
                WordItem("jw15", "Landmarks & Worlds", "Desert"),
                WordItem("jw16", "Landmarks & Worlds", "Jungle"),
                WordItem("jw17", "Landmarks & Worlds", "Swamp"),
                WordItem("jw18", "Landmarks & Worlds", "Cave")
            )
        ),
        ContentPack(
            id = "builtin_justone_flavors",
            title = "Flavors & Pantry",
            description = "Single-word dishes, fruits, and bakery picks exclusive to Just One.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("jf1", "Flavors & Pantry", "Croissant"),
                WordItem("jf2", "Flavors & Pantry", "Papaya"),
                WordItem("jf3", "Flavors & Pantry", "Pineapple"),
                WordItem("jf4", "Flavors & Pantry", "Mango"),
                WordItem("jf5", "Flavors & Pantry", "Cupcake"),
                WordItem("jf6", "Flavors & Pantry", "Pistachio"),
                WordItem("jf7", "Flavors & Pantry", "Tiramisu"),
                WordItem("jf8", "Flavors & Pantry", "Artichoke"),
                WordItem("jf9", "Flavors & Pantry", "Baguette"),
                WordItem("jf10", "Flavors & Pantry", "Blueberry"),
                WordItem("jf11", "Flavors & Pantry", "Guacamole"),
                WordItem("jf12", "Flavors & Pantry", "Macaroni"),
                WordItem("jf13", "Flavors & Pantry", "Marshmallow"),
                WordItem("jf14", "Flavors & Pantry", "Strawberry"),
                WordItem("jf15", "Flavors & Pantry", "Pomegranate"),
                WordItem("jf16", "Flavors & Pantry", "Ravioli"),
                WordItem("jf17", "Flavors & Pantry", "Lasagna"),
                WordItem("jf18", "Flavors & Pantry", "Doughnut")
            )
        ),
        ContentPack(
            id = "builtin_justone_culture",
            title = "Stories, Arts & Fun",
            description = "Vivid characters, instruments, and classic things anyone can describe.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("jc1", "Stories, Arts & Fun", "Guitar"),
                WordItem("jc2", "Stories, Arts & Fun", "Carousel"),
                WordItem("jc3", "Stories, Arts & Fun", "Mask"),
                WordItem("jc4", "Stories, Arts & Fun", "Treasure"),
                WordItem("jc5", "Stories, Arts & Fun", "Astronaut"),
                WordItem("jc6", "Stories, Arts & Fun", "Detective"),
                WordItem("jc7", "Stories, Arts & Fun", "Magician"),
                WordItem("jc8", "Stories, Arts & Fun", "Sculpture"),
                WordItem("jc9", "Stories, Arts & Fun", "Dragon"),
                WordItem("jc10", "Stories, Arts & Fun", "Puppet"),
                WordItem("jc11", "Stories, Arts & Fun", "Carnival"),
                WordItem("jc12", "Stories, Arts & Fun", "Balloon"),
                WordItem("jc13", "Stories, Arts & Fun", "Pirate"),
                WordItem("jc14", "Stories, Arts & Fun", "Crown"),
                WordItem("jc15", "Stories, Arts & Fun", "Trophy"),
                WordItem("jc16", "Stories, Arts & Fun", "Wizard"),
                WordItem("jc17", "Stories, Arts & Fun", "Mermaid"),
                WordItem("jc18", "Stories, Arts & Fun", "Robot")
            )
        ),
        ContentPack(
            id = "builtin_justone_seasonal",
            title = "Seasonal & Party",
            description = "Holiday and celebration single words kept separate from Imposter.",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(
                WordItem("js1", "Seasonal & Party", "Garland"),
                WordItem("js2", "Seasonal & Party", "Mistletoe"),
                WordItem("js3", "Seasonal & Party", "Reindeer"),
                WordItem("js4", "Seasonal & Party", "Sleigh"),
                WordItem("js5", "Seasonal & Party", "Scarecrow"),
                WordItem("js6", "Seasonal & Party", "Dreidel"),
                WordItem("js7", "Seasonal & Party", "Costume"),
                WordItem("js8", "Seasonal & Party", "Barbecue"),
                WordItem("js9", "Seasonal & Party", "Bouquet"),
                WordItem("js10", "Seasonal & Party", "Ribbon"),
                WordItem("js11", "Seasonal & Party", "Tinsel"),
                WordItem("js12", "Seasonal & Party", "Wreath"),
                WordItem("js13", "Seasonal & Party", "Chimney"),
                WordItem("js14", "Seasonal & Party", "Lantern"),
                WordItem("js15", "Seasonal & Party", "Snowflake"),
                WordItem("js16", "Seasonal & Party", "Cranberry"),
                WordItem("js17", "Seasonal & Party", "Caramel"),
                WordItem("js18", "Seasonal & Party", "Frosting")
            )
        ),

        // ==================== ACT YOUR AGE MIXED DECK ====================
        ContentPack(
            id = "builtin_act_your_age_mixed",
            title = "Act Your Age: All-Ages Mix",
            description = "160 in-character lifestyle, nostalgia, habit, and hypothetical questions for guessing ages 1–100.",
            mode = GameMode.AGE_QUESTIONS,
            targetGame = PackTargetGame.ACT_YOUR_AGE,
            wordItems = listOf(
                "What time did you wake up this morning, and how did you feel about it?",
                "What is the best snack you could possibly find in the kitchen right now?",
                "How do you usually spend a rainy Sunday afternoon?",
                "What was your favorite thing to do right after school or work?",
                "If you won $500 today, what is the very first thing you'd spend it on?",
                "What song always makes you turn the volume all the way up?",
                "What kind of shoes do you wear almost every single day?",
                "How do you react when plans get canceled at the last minute?",
                "What is the latest you can stay awake without regretting it tomorrow?",
                "What is your go-to order at a diner or breakfast spot?",
                "How often do you check your phone in the first hour after waking up?",
                "What is one household chore you actually do not mind doing?",
                "If you went to a carnival today, which ride or booth are you heading to first?",
                "What movie have you rewatched more times than you can count?",
                "What does a truly exhausting day look like for you?",
                "How do you usually find out about breaking news or big events?",
                "What is the oldest piece of clothing still hanging in your closet?",
                "What kind of birthday party sounds like absolute perfection to you?",
                "When was the last time you climbed a tree or jumped in a puddle?",
                "What do you drink the most of during a normal week?",
                "How do you take notes or remember important dates?",
                "What is the best gift you have ever unwrapped on a holiday?",
                "How comfortable are you parallel parking on a busy street?",
                "What is something totally normal today that still surprises you?",
                "What would your dream treehouse or backyard hangout look like?",
                "How do you spend a long car ride when you're not driving?",
                "What is one smell that immediately reminds you of home?",
                "How fast do you answer a text message from a close friend?",
                "What flavor of ice cream do you order without even looking at the menu?",
                "What is the weirdest food combination you genuinely enjoy?",
                "How many pillows are on your bed right now?",
                "What would make you instantly walk out of a noisy restaurant?",
                "What game or toy could keep you entertained for hours?",
                "How do you feel about roller coasters that go upside down?",
                "What is your favorite meal to cook—or ask someone else to cook for you?",
                "When did you last send a handwritten letter or postcard?",
                "What kind of weather makes you happiest?",
                "How do you pick what to watch when you turn on the TV?",
                "What is something you used to hate eating that you enjoy now?",
                "What do you always keep in your pockets, backpack, or bag?",
                "How do you celebrate getting good news?",
                "What is a rule in your house that everyone has to follow?",
                "If someone gave you a brand-new bicycle tomorrow, where are you riding it?",
                "What is the scariest animal you'd still want to see at a zoo?",
                "How do you handle a slow internet connection?",
                "What time do you prefer to eat dinner?",
                "What is a slang word you hear people use that confuses or amuses you?",
                "Which holiday gets you the most excited every year?",
                "What kind of music plays in the background while you clean up?",
                "How do you react when someone offers you vegetables with dinner?",
                "What is your strategy at an all-you-can-eat buffet?",
                "What was the coolest new gadget you ever got to try?",
                "How much caffeine do you need to get through a Monday?",
                "What would you buy first if you had unlimited credit at a hardware store?",
                "How do you feel about sleeping past 9:00 AM on weekends?",
                "What is your favorite board game or card game to play with family?",
                "Have you ever actually watched an entire black-and-white movie?",
                "What happens if you eat too much sugar right before bedtime?",
                "What is the longest road trip you've ever taken?",
                "How do you greet neighbors when you pass them outside?",
                "What kind of costume would you wear to a neighborhood costume contest?",
                "How often do you carry actual cash or coins with you?",
                "What makes your knees or back feel a little stiff?",
                "What cartoon or TV show theme song do you still know by heart?",
                "How long can you go without looking at any screen?",
                "What is the most grown-up purchase you've made recently?",
                "What kind of cereal belongs at the very top of your pantry?",
                "If you got a snow day tomorrow, what are you doing first?",
                "How do you listen to your favorite album from start to finish?",
                "What is the best superpower to make everyday errands easier?",
                "How do you feel when a surprise guest knocks on the front door?",
                "What is a skill you'd love to learn if you had a free month?",
                "How spicy do you like your food on a burger or taco night?",
                "What was your favorite hiding spot when playing hide-and-seek?",
                "How do you usually get around town on a busy Saturday?",
                "What kind of chair in the living room do you claim immediately?",
                "What is something you collect or used to collect proudly?",
                "How carefully do you read assembly instructions before building something?",
                "What is your ideal temperature setting on the thermostat?",
                "What soup hits the spot whenever you're feeling under the weather?",
                "What is one fashion trend you refuse to ever wear?",
                "How do you prefer to talk to family who live far away?",
                "What makes a weekend morning feel extra special?",
                "How do you handle loud fireworks late at night?",
                "What is the hardest part about packing for a weekend trip?",
                "What classic sandwich will never go out of style?",
                "Have you ever rented a movie from a store shelf?",
                "What kind of pet sounds like the best companion for you?",
                "How early do you arrive at an airport or train station?",
                "What is your favorite seat in a movie theater?",
                "How do you feel about eating birthday cake for breakfast?",
                "What kind of jokes always make you laugh out loud?",
                "What would your dream job look like if money didn't matter?",
                "How do you spend the last 30 minutes before falling asleep?",
                "What is something you look forward to every summer?",
                "How good are you at remembering phone numbers without checking contacts?",
                "What kind of soup or salad starter do you never skip?",
                "What happens when you try to assemble flat-pack furniture?",
                "What is your favorite way to relax outdoors?",
                "How do you feel about surprises on your birthday?",
                "What is a store you could wander around in for an hour without buying anything?",
                "How do you take your coffee, tea, or morning cocoa?",
                "What is the earliest memory you have of a family vacation?",
                "How do you feel about dancing in front of friends and family?",
                "What kind of photo album or camera do you use most?",
                "How would you react if your power went out for an entire evening?",
                "What is one piece of advice you'd give to someone younger than you?",
                "What is the best topping to put on pancakes or waffles?",
                "How often do you nap in the middle of the afternoon?",
                "What sport or playground game are you still secretly competitive at?",
                "What kind of book or magazine do you pick up first?",
                "How do you celebrate the arrival of a brand-new year?",
                "What is something simple that makes you feel completely fancy?",
                "How comfortable are you talking to strangers in a checkout line?",
                "What kind of soup cracker or bread side goes best with chili?",
                "If you found a dusty box of old photos, who would you call first to look through it?",
                "How do you feel about staying in a tent in the woods overnight?",
                "What is the first thing you check when picking a spot to sit at a park?",
                "What dessert disappears fastest at your family gatherings?",
                "How do you organize apps or icons on your home screen—or paper notes on a fridge?",
                "What kind of radio station or playlist fits a sunny drive best?",
                "What is a silly fear you either still have or finally outgrew?",
                "How picky are you about which mug or cup you drink from?",
                "What is the most memorable concert, recital, or live show you've seen?",
                "How do you spend a snowstorm or heavy rainstorm when roads are closed?",
                "What would you order if a food truck parked right outside your house?",
                "How long do your sneakers usually last before they look worn out?",
                "What kind of candy from a candy jar do you reach for first?",
                "How do you stay awake during a super long meeting or class?",
                "What is your favorite part about going to a library or bookstore?",
                "How do you react when someone asks you to help move heavy boxes?",
                "What is the best backyard barbecue side dish of all time?",
                "Have you ever written an essay or report on a typewriter or desktop computer?",
                "What kind of alarm sound actually gets you out of bed?",
                "How often do you buy physical newspapers, magazines, or comic books?",
                "What is your favorite seasonal drink when the weather turns cold?",
                "How good are you at spotting constellations or shapes in the clouds?",
                "What kind of roller skates or scooter would you pick today?",
                "How do you keep your groceries organized when bringing them inside?",
                "What is a hobby that looks peaceful but turns out to be hard work?",
                "How do you prefer to learn how to fix something broken around the house?",
                "What is your favorite kind of pie—warm or straight from the fridge?",
                "How do you react when a brand-new slang phrase pops up everywhere?",
                "What is the funniest excuse you've ever heard for being late?",
                "How much luggage do you bring on a three-day trip?",
                "What kind of Saturday morning activity makes the whole week worth it?",
                "Have you ever memorized a friend's landline phone number by heart?",
                "What is one meal you could happily eat three days in a row?",
                "How fast do you fall asleep once your head hits the pillow?",
                "What kind of tree, flower, or plant makes a yard look best?",
                "How do you feel about playing video games with a controller?",
                "What is the best sound to wake up to on a quiet morning?",
                "How often do you lose your keys, glasses, or favorite toy?",
                "What kind of souvenir do you always bring home from a trip?",
                "If you could freeze one time of day forever, which hour are you picking?",
                "How do you celebrate getting through a really tough week?",
                "What is a classic neighborhood tradition you wish happened more often?",
                "What snack makes every movie night ten times better?",
                "How would you explain your favorite hobby to a curious visitor?",
                "What is the best piece of wisdom you heard from a grandparent or teacher?"
            ).mapIndexed { index, prompt ->
                WordItem(
                    id = "aya${index + 1}",
                    category = "Act Your Age",
                    word = prompt
                )
            }
        ),
        HERD_MENTALITY_CLASSIC_PACK,
        BLANK_SLATE_CLASSIC_PACK
    )
}
