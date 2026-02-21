package com.jimmy

val topCommands = listOf(
    JimbotCommand(
        CommandType.Help,
        listOf(
            JimbotSubCommand(SubCommandType.ListAllCommands),
            JimbotSubCommand(SubCommandType.ListGroupsCommands,listOf(Argument(ArgumentType.Command,false))),
            JimbotSubCommand(SubCommandType.SubCommand,listOf(Argument(ArgumentType.SubCommand,false))),
            JimbotSubCommand(SubCommandType.LazyCwl),
            JimbotSubCommand(SubCommandType.WhatIsFwa),
            JimbotSubCommand(SubCommandType.Rules),
            JimbotSubCommand(SubCommandType.Reqs),
        )
    ), // Help
    JimbotCommand(
        CommandType.Recruitment,
        listOf(
            JimbotSubCommand(SubCommandType.Approve, listOf(Argument(ArgumentType.Bool, true, "force"))),
            JimbotSubCommand(SubCommandType.Restart),
            JimbotSubCommand(SubCommandType.Hello, listOf(Argument(ArgumentType.User))), // Hello
            JimbotSubCommand(SubCommandType.C, listOf(Argument(ArgumentType.PlayerTag, false))), // C
            JimbotSubCommand(SubCommandType.Wel), // listOf(Argument(ArgumentType.Count)) Wel
        ),
        listOf(Validator(ValidatorType.Role, roleSet("gate")))
    ), // Recruitment
    JimbotCommand(
        CommandType.Leadership,
        listOf(
            JimbotSubCommand(
                SubCommandType.Promote,
                listOf(Argument(ArgumentType.User, false))
            ), // Promote
            JimbotSubCommand(
                SubCommandType.Demote,
                listOf(Argument(ArgumentType.User, false))
            ), // Demote
            JimbotSubCommand(
                SubCommandType.RsRole,
                listOf(Argument(ArgumentType.User, false))
            ), // RsRole
            JimbotSubCommand(
                SubCommandType.Staff,
                listOf(Argument(ArgumentType.User, false),Argument(ArgumentType.Clan, false))
            ), // Staff
            JimbotSubCommand(
                SubCommandType.UnStaff,
                listOf(Argument(ArgumentType.User, false))
            ), // UnStaff
            JimbotSubCommand(
                SubCommandType.Gatekeeper,
                listOf(Argument(ArgumentType.User, false))
            ), // Gate
            JimbotSubCommand(
                SubCommandType.UnGatekeeper,
                listOf(Argument(ArgumentType.User, false))
            ), // UnGate
        ),
        listOf(Validator(ValidatorType.Role, roleSet("lead")))
    ), // Leadership
    JimbotCommand(
        CommandType.Clan,
        listOf(
            JimbotSubCommand(SubCommandType.ClanEmbeds),
            JimbotSubCommand(
                SubCommandType.Enter,
                listOf(Argument(ArgumentType.User, false))
            ), // ClanRole
            JimbotSubCommand(
                SubCommandType.Exit,
                listOf(Argument(ArgumentType.User, false))
            ), // Exit
        ),
        listOf(Validator(ValidatorType.Role, roleSet("lead","co")))
    ), // Clan
    JimbotCommand(
        CommandType.Player,
        listOf(
            JimbotSubCommand(
                SubCommandType.THUp,
                listOf(Argument(ArgumentType.User, false)),
                listOf(Validator(ValidatorType.Role, roleSet("lead","co")))
            ), // ThUp
            JimbotSubCommand(
                SubCommandType.THDown,
                listOf(Argument(ArgumentType.User, false)),
                listOf(Validator(ValidatorType.Role, roleSet("lead","co")))
            ), // ThDown
            JimbotSubCommand(
                SubCommandType.Profile,
                listOf(Argument(ArgumentType.User))
            ), // Profile
            JimbotSubCommand(
                SubCommandType.M1,
                listOf(Argument(ArgumentType.User,false),Argument(ArgumentType.Bool,name = "remove")),
                listOf(Validator(ValidatorType.Role, roleSet("lead","co")))
            ), // M1
        )
    ), // Player
    JimbotCommand(
        CommandType.Sync,
        listOf(
            JimbotSubCommand(
                SubCommandType.SyncPost,
                listOf(Argument(ArgumentType.Timestamp, false)),
                listOf(Validator(ValidatorType.Role, roleSet("hjr")))
            ), // Sync
            JimbotSubCommand(
                SubCommandType.Rep,
                listOf(Argument(ArgumentType.User, false),Argument(ArgumentType.Clan, false)),
                listOf(Validator(ValidatorType.Role, roleSet("lead")))
            ), // Rep
            JimbotSubCommand(
                SubCommandType.UnRep,
                listOf(Argument(ArgumentType.User, false)),
                listOf(Validator(ValidatorType.Role, roleSet("lead")))
            ), // UnRep
        )
    ), // Sync
    JimbotCommand(
        CommandType.Management,
        listOf(
            JimbotSubCommand(
                SubCommandType.NewClan,
                listOf(
                    Argument(ArgumentType.String, false, "clan_full_name"),
                    Argument(ArgumentType.ClanTag, false, "clan_tag"),
                    Argument(ArgumentType.User, false, "leader"),
                    Argument(ArgumentType.Color, false)
                )
            )
        ),
        listOf(Validator(ValidatorType.Role, roleSet("tLead")))
    )
)
