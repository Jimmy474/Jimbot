# PHASE 1: CORE IMPROVEMENTS

✅ Generate bySlashName map
: **Difficulty:** Medium
: **Impact:** Very High

> **Notes:**
> - Replace associateBy runtime logic
> - Generate mapOf("root:sub" -> CommandInstance)

✅ Duplicate command detection
: **Difficulty:** Easy
: **Impact:** High

> **Notes**
> - Detect duplicate root:sub keys
> - Fail at compile-time

✅ Move metadata to @SlashCommand
: **Difficulty:** Medium
: **Impact:** Very High

> **Notes**
> - root, sub, description inside annotation
> - Custom overrides or automated class name derivation

## STATUS: FINISHED
