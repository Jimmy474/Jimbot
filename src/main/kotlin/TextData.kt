package com.jimmy

import com.jimmy.database.emojiMap

const val SERVER_NAME = "Stewerver"
const val SERVER_NAME_WITH_EMOJI = "<:thestatue:1383382077386260500> $SERVER_NAME"
const val SERVER_NAME_WITH_ANIME = "<a:stewsmile:1380113483151966278> $SERVER_NAME"
val WELCOME_MESSAGE = """
### __If You Want To Join Us Please Follow The Steps Below__
* __**Step 1 **__: Select An FWA Base From <#${channelsList["fwaBases"]}> Based On Your Town Hall Level And Set It As Your Active War Base.
* __**Step 2 **__: Read And Prepare All The Information Listed Below In The `Information Asked In The Modal Window` Section.
* __**Step 3 **__: Click The 🆕 Button Below.
* __**Step 4 **__: Fill Out The Details Asked In The Popped Up Modal Window.

### __Information Asked In The Modal Window__
* __**Player Tag**__ : Your In Game Player Tag With Hashtag. E.g. : `#123abc456d`.
> * Player Tag With Hashtag Can Never Be More Than 10 Characters.
* __**Age**__ : Your Age.
* __**Country**__ : The Country That You Live In.
* __**Screenshot 1**__ : Screenshot Of Your In Game Profile Tab.
* __**Screenshot 2**__ : Screenshot Of Your Active War Base In Photo Mode.
* __**Screenshot 3**__ : Screenshot Of Your Active War Base Selection Screen.
-# * Please Fill All Details Honestly And Truthfully.

### Additional Information
-# * <[clipboard]> Run `/help reqs` To Check The Minimum Requirements To Join Us.
-# * <[info]> If You Need Information About Fwa Check Out <#${channelsList["whatFwa"]}> Channel.
-# * <[cocshield]> For Our Clans Checkout <#${channelsList["clans"]}>.
-# * <[verify]> Once Approved, You Will Be Moved To <#${channelsList["approved"]}> Channel.
""".trimIndent()


/*
* __**Step 1 **__: Send Your Player Tag <[hashtag]> In A Separate Message
> Use: `/pt` If You Need Help Finding Your Player Tag.
* __**Step 2 **__: Post Screenshot Of '**My Profile**' Tab <[ig]>
> Use: `/ss` To See A Tutorial On How To Send Your Profile Screenshot.
* __**Step 3 **__: Set Fwa Base As Active War Base And Post A Screenshot <[camera]>
> Use: `/base` For Instructions On How To Send Your Fwa Base Screenshot.
* __**Step 4 **__: Your Age And Location <[globe]>
* __**Step 5 **__: Please Tag <[pin]> <@&${roleAliasMap["gate"]?.id}> Once You Posted The Information And We Will Assist You Further.
### Additional Information
-# * <[clipboard]> Type `;reqs` To Check The Minimum Requirements
-# * :tools: If You Need A Fwa Base Go To <#${channelsList["fwaBases"]}> Channel And Copy The Fwa Base Corresponding To Your Townhall Level.
-# * <[info]> If You Need Information About Fwa Check Out <#${channelsList["whatFwa"]}> Channel.
-# * <[cocshield]> For Our Clans Checkout <#${channelsList["clans"]}>.
-# * <[verify]> Once Approved, You Will Be Moved To <#${channelsList["approved"]}> Channel.
*/

val REQUIREMENTS_MESSAGE = """
<[th13]> TH13 / <[th14]> TH14 / <[th15]> TH15 / <[th16]> TH16 / <[th17]> TH17
### Required Troops
* <[icgoblin]> Goblins : `7+` [(0)]
* <[icballoon]> Balloons : `9+` [(1)]
* <[icblimp]> Battle Blimp : `2+` [(2)]
### Any Two
* <[icdragon]> Dragons : `9+` [(3)]
* <[icedragon]> E-Dragons : `5+` [(4)]
* <[icyeti]> Yetis : `4+` [(5)]
* <[icvalkyrie]> Valkyrie : `9+` [(6)]
""".trimIndent()

val NOTES_MESSAGE = """
### Notes
-# * <[envelope]> We Accept Only One Account Per Person
-# * <[info]> If You Need Info About FWA, Check Out <#${channelsList["whatFwa"]}>
-# * <[pin]> Ping <@&${roleAliasMap["gate"]?.id}> If You Need Any Further Assistance
""".trimIndent()

val APPROVED_MESSAGE = """
<[arrowb2]> You Have Been Approved To Join Our <#${channelsList["clans"]}> <[shield]>
<[arrowb2]> This Channel Acts As A Waitlist For Our Clans.️ <[clock]>
<[arrowb2]> Leaders And Co Leaders Will Ping Here According To Their Clan Requirements And Spots Available In The Clan. <[pin]>
<[arrowb2]> Check <#${channelsList["memLog"]}> To See How Often Spots Are Posted. <[check]>
<[arrowb2]> Visit <#${channelsList["support"]}> If You Have Any Questions. <[quesclaim]>
<[arrowb2]> In The Meantime Feel Free To Explore The Server. <[explore]>
""".trimIndent()

val MISSING_MESSAGE = """
<[arrowb]> You Don'T Meet One Or More Requirements To Join A Fwa Clan.
> Please Try Upgrading Your Base According To Our Requirements And We Will Love To Give Space For You In The Future.
-# Use The Command `;reqs` To Check The Minimum Requirements. 
-# When You Meet The Minimum Requirements You Can Use `;uqf` Command And Follow The Steps There.
""".trimIndent()

val ENTRY_POST_DELETE_MESSAGE = """
Your Entry Post Is Deleted Because Of One Of The Following Reasons,
<[arrowb]> Post Title Contained Other Part Than Player Tag
<[arrowb]> Player Tag Was Invalid

### Steps To Apply Correctly
1. ***Title*** : In Game Player Tag With Hashtag.
> * **Only ** Enter Your `Player Tag` And **No Other Thing**.
> * E.g. : `#123abc456d`.
> * Player Tag With Hashtag Can Never Be More Than 10 Characters.
> * If You **Fail **To Do Step 1  Correctly Then The Post Will Be Automatically **Deleted** And You Will Have To **Wait** For `2 Hours` To Make A New Post.
2. ***Attach*** : A Screenshot Of Your In Game `My Profile` Tab.
> * Your Player Tag Must Be Visible.
> * It Is Required To Verify That Your Player Tag Is Same.
3. ***Attach*** : A Screenshot Of Your `Active War Base`.
> * It Must Be An $SERVER_NAME_WITH_EMOJI FWA Base.
> * FWA Bases Are Different If You Need An FWA Base Check Out <#${channelsList["fwaBases"]}> Channel.
> * For Comprehensive Guidelines Regarding Building FWA Bases Check Out <#${channelsList["fwaBaseGuide"]}> Channel.
> * For More Info On FWA Check Out <#${channelsList["whatFwa"]}> Channel.
4. ***Attach*** : A Screenshot Of You Active War Base `Selection Screen` 
> * The FWA Base Must Be Selected As Active War Base
> * This Is Required To Verify That It Is Indeed Your Active War Base.
""".trimIndent()

val FAILED_REQ_MESSAGE = """
Your Entry Process Has Been Paused Because You Didn't Met Our Basic Requirements. 

### To Re Start The Process 
* Upgrade Townhall ( If You Failed Because Of That )
* Upgrade Your Troops ( If You Failed Because Of That )
* Run `;restart` Command In This Channel To Verify The Requirements And Restart The Process
""".trimIndent()

val CLAN_EMBED_MESSAGE = """
${emojiMap["info"]} __**Info**__
${emojiMap["bullet"]} $SERVER_NAME_WITH_ANIME
${emojiMap["bullet"]} ${emojiMap["diamond"]} Official FWA
${emojiMap["bullet"]} ${emojiMap["ch10"]} Capital Hall 10
> ${emojiMap["bullet"]} ${emojiMap["legendsleague"]} Legends League
${emojiMap["bullet"]} ${emojiMap["envelope"]} Accepting ${emojiMap["th14"]} TH14+
${emojiMap["bullet"]} ${emojiMap["cocfight"]} CWL In Separate Clans
> ${emojiMap["bullet"]} ${emojiMap["th13"]} TH13+ : ${emojiMap["mastersleague"]} Masters League II
> ${emojiMap["bullet"]} ${emojiMap["th17"]} TH17 : ${emojiMap["mastersleague"]} Masters League I
""".trimIndent()

val LAZY_CWL_MESSAGE = """
${emojiMap["bullet"]} Basically "Lazy Cwl" Means You Continue Playing Fwa In Your Home Clans And Play Cwl In Separate Disposable Clans At The Same Time For Double Profit.
${emojiMap["bullet"]} The Players Who Want To Play Cwl Need To Hop Back And Forth For A Week.
${emojiMap["bullet"]} As There Is Only One Active War Base Setting, They Need To Keep Fwa Bases.
${emojiMap["bullet"]} In Cwl They Don'T Need To Win Wars Or Fill Defensive Ccs, Just Get 8 Stars From 7 Attacks For Max Medals. "Lazy" Indeed :-)
${emojiMap["bullet"]} Granted, They Won'T Win Wars, But That Doesn'T Matter!
${emojiMap["bullet"]} Once The Cwl Clans Drop To Low In Leagues Just Dump Them And Start Fresh Ones.
${emojiMap["bullet"]} Lazy Cwl Is A Compromise To Make Medals Easily Available To Farmers Who Don'T Like Competitive Gameplay.
${emojiMap["bullet"]} Bonus Will Be Given On The Basis Of Highest (Donation + Received) Numbers In The Last Season.
""".trimIndent()

val WHAT_IS_FWA_MESSAGE = """
## FWA
${emojiMap["bullet"]} Farm War Alliance Is A Group Of Over 800+ Clans Whose Primary Goal Is To Match Against Each Other In Arranged Wars. Our Focus Is To Be Able To Harvest The Free Loot Generated By The Clash System, Easy Stars And Generous Clan Xp.

## Basic Rules
${emojiMap["arrowb"]} Set Fwa Base As Your Active War Base (You Can Copy These Bases From The <#${channelsList["fwaBases"]}> Channel)
${emojiMap["arrowb"]} Opt In For Wars (Your War Preference Should Be Green)
${emojiMap["arrowb"]} Follow Clan Mails.

## Perks of Joining FWA
${emojiMap["arrowb2"]} Stress Free Farm Wars
${emojiMap["arrowb2"]} Lazy Cwl In Master League
${emojiMap["arrowb2"]} Easy Loot Resulting In Faster Base And Heroes Upgrade
${emojiMap["arrowb2"]} Easy War Stars
${emojiMap["arrowb2"]} You Can Continuously Upgrade Your Heroes
${emojiMap["arrowb2"]} Average Loot Per War Varies From 700 K 2 45 Million Depending On Your Townhall

## Win/Lose Determination
${emojiMap["bullet"]} All The Fwa Clans Starts The War At The Same Time. There'S A 90% + Probability Of Matching With Other Fwa Clan.
${emojiMap["bullet"]} Win/Lose In Fwa Wars Is Predetermined On The Basis Of Points.
${emojiMap["bullet"]} You Can Check The Points Of Every Fwa Clan At - [FWA Points](https://points.fwafarm.com/clans)

## Still Confused
${emojiMap["bullet"]} For More Information About Fwa Go To 
> ${emojiMap["arrowb"]} [Website](https://farmwaralliance.org/)
> ${emojiMap["arrowb"]} [Youtube](https://youtu.be/wREMBjFC4gA
""".trimIndent()

val TH_UPGRADE_FAQS_MESSAGE = """
# __FAQs__
## 1. __When To Upgrade Your Townhall__
> * To Avoid War Mismatches We Try To Keep A Certain War Composition. 
> * **You** Are **Required** To **Inform Us** If You Want To Upgrade Your Townhall (Even If You Are Fully Maxed For Your Th). 
> * Additionally, You Need To Have A Certain Amount Of Defensive War Weight Before Even Considering Upgrading Your Th.
> * If You Rush With Low War Weight We Might Have To Kick You Out.

## 2. __Required War Weights Before Upgrading__
> * `TH16 -> TH17 : 158K (31600 x 5)`
> * `TH15 -> TH16 : 148K (29600 x 5)`
> * `TH14 -> TH15 : 138K (27600 x 5)`
> * `TH13 -> TH14 : 128K (25600 x 5)`

## 3. __How To Check Your War Weight__
> * Visit Your Base In Either A **Friendly Challenge** Or During **War Day** (Not Preparation Day!).
> * Check How Much Gold Is Stored In Your Th. Take This Value And Multiply It By 5. 
> * You Can Then Compare It With The Values Above. If Your Calculated Value Doesn'T End With 000 Or Is Way Higher Or Lower, Then You Did Something Wrong.
> * Use `;ww` Command For Detailed Guide.
> * You Can Also Check This [Website](https://hannesman.github.io/WarWeight/) To See If You Are Good To Upgrade To Next Townhall Level.

## **__NOTE__** : **Confirm with your clan staff before upgrading your townhall.**
""".trimIndent()

val TH_UPGRADE_FAQS_MESSAGE_2 = """
# __**Upgrade Priority - What To Upgrade First**__
To Increase Your War Weight You Need To Upgrade You Defences. Below Is A Guide With The Upgrade Priority For Each Th To Increase Your War Weight Effectively.
## * __**TH17**__
> 1. Fire Spitter Lvl 1 & 2
> * Multi Gear Tower Lvl 1 & 2
> * 3 Rd Ricochet Cannon And Multi Archer Tower Lvl 1
> * Monolith
> * Town Hall Inferno Artillery
> * Inferno Towers
> * Multi Archer Tower And Ricochet Cannon Lvl 3
> * Scattershots
> * X Bows
* __**Note :**__ Placing Fire Spitter And Merging The Defenses (Lvl 1) Is The Top Priority To Increase War Weight At Th 17.

## * __**TH16**__
> 1. Ricochet Cannons Lvl 1 & Lvl 2 = Multi Archer Towers Lvl 1 & Lvl 2
> * Scattershots
> * Inferno Towers
> * X Bows
> * Builder Huts
* __**Note :**__ Merging The Defenses (Lvl 1) Is The Top Priority To Increase War Weight At TH16. **Before You Upgrade To TH17, Max 2 More Cannons And 2 More Archer Towers Each At TH16.**

## * __**TH15**__
> 1. Monolith
> * Spell Towers
> * Scattershots
> * Eagle Artillery
> * Town Hall (Giga Inferno)
> * Inferno Towers
> * X-Bows
> * Builder Huts
* __**Note :**__ Placing Down Monolith And The 2 Spell Towers Is The Top Priority To Increase War Weight At TH15. **Before You Upgrade To TH16, Max 4 Cannons And 4 Archer Towers At TH15**

## * __**TH14**__
> 1. Builder Huts
> * Scattershots
> * Eagle Artillery
> * Town Hall (Giga Inferno)
> * Inferno Towers
> * X-Bows
* __**Note :**__ Maxing Out Builder Huts Is Top Priority At Th 14, Magic Items Are Good For Scattershots And Eagle Artillery

## * __**TH13**__
> 1. Scattershots
> * Eagle Artillery
> * Town Hall (Giga Inferno)
> * Inferno Towers
> * X-Bows

## * __**TH12**__
> 1. Town Hall (Giga Tesla)
> * Eagle Artillery
> * Inferno Towers
> * X-Bows

## * __**TH11**__
> 1. Eagle Artillery
> * Inferno Towers
> * X-Bows
> * Wizard Towers
""".trimIndent()

val RULES_MESSAGE = """
📚 By Staying In Our Server Or Clans You Are Expected To Follow These Rules.

☠️ If You Violate Any Of The Following Rules, You May Receive A Warning, A Mute Or A Kick.

💡 You Are Expected To Follow:
🏷️ Discord [Terms Of Service (ToS)](https://discord.com/guidelines)
🏷️ Discord Community Guidelines
🏷️ Clash of Clans [Terms Of Service (ToS)](https://supercell.com/en/terms-of-service/)

🛡️ We Reserve The Right To:
🏷️ Delete Your Messages.
🏷️ Mute, Kick Or Ban You From Our Server Or Our Clans
🏷️ Restrict Your Permissions On The Server.
🏷️ File A Report For A Fwa Flag Or Ban.

📑 Each Clan May Have Their Own Set Of Rules, It'S Your Job To Be Aware Of Those As A Clan Member - Check Out Clans Where You Can Find Rules.

🏷️ Only Use English
🏷️ Do Not Send Any Nsfw Content
🏷️ Don'T Be Racist
🏷️ Don'T Spam
🏷️ Don'T Send Discord Invites In Any Channel Or In Dms
🏷️ Don'T Be Rude
🏷️ Don'T Phish Accounts Or Clans
🏷️ Don'T Talk About Sharing Accounts
🏷️ Don'T Discuss The Selling Or Trading Of Coc Accounts/Clans. (Will Result In A Ban Without Warning)

🕵️ Discord Related Issues Are Enforced By ${roleAliasMap["tLead"]?.mention}.

👑 Admins Hold Final Judgement In Enforcing Rules.
""".trimIndent()

fun reqsInjection(thLevel: Int, list: List<Boolean>? = null): String {
    var message = REQUIREMENTS_MESSAGE

    list?.forEachIndexed { i, value ->
        message = message.replace("\\[\\($i\\)]".toRegex(), if (value) "<[greentick]>" else "<[redcross]>")
    } ?: run{
        (0..1).forEach { i ->
            message = message.replace("\\[\\($i\\)]".toRegex(), "")
        }
        return injectEmoji(message)
    }

    val neg = if (thLevel !in 13..17) "<[redcross]>" else ""
    for (th in 13..17) {
        val regex = Regex("TH$th(?!\\s*<[greentick|redcross]*>)") // optional: avoid re-replacing
        message = message.replace(regex, if (thLevel == th) "TH$th <[greentick]>" else "TH$th $neg")
    }

    return injectEmoji(message)
}

fun injectEmoji(text: String): String {
    val regex = Regex("<\\[(.+?)]>")

    return regex.replace(text) { match ->
        val name = match.groupValues[1]
        emojiMap[name]?.toString() ?: match.value
    }
}