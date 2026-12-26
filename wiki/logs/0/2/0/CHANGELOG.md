# Changelog: 0.2.0

**Released:** 2026-12-26

A server now decides whether parties have an inventory, an ender chest, both or neither.

## Added

- `/party inventory set <true|false>` and `/party enderchest set <true|false>` for operators and the console. They count at once and are
  saved in the database.
- The permissions `mcbarbatos.mcparty.inventory.set`, `mcbarbatos.mcparty.enderchest.set` and `mcbarbatos.mcparty.files`. The last one lets
  the AI read and change text files in the folder of MCParty for you.
- For developers: `isStorageEnabled` and `setStorageEnabled` in `MCPartyProvider`.

## Changed

- The inventory and the ender chest of a party are off until you switch them on.
- MCParty needs MCLibs 0.12.0 or newer.

## Upgrading

1. Update MCLibs to 0.12.0 or newer.
2. In 0.1.0 parties always had both. Run `/party inventory set true` and `/party enderchest set true` to have them back. The items stay
   stored until then. Restart the other servers that share the settings.
