# AGENTS.md — ExpenseSplit

Instructions for AI agents working on this repository. Read before making changes.

## 1. Project Overview

ExpenseSplit is a Kotlin Android application built with Jetpack Compose and Material 3.

The app supports creating groups, adding members, recording shared expenses, and viewing settlement transfers.

The main implementation target is `GroupScreen.kt`. The project uses an in-memory data layer and an existing settlement calculator.

Follow the assignment requirements and use Figma as the visual reference.

## 2. Important Rules

- Do not modify files marked `DO NOT EDIT` unless the user explicitly approves a specific change.
- Never reimplement settlement calculations. Use the existing `SettlementCalculator`.
- Inspect and reuse existing components before creating new ones.
- Follow the actual Figma design. Inspect its layout, colors, typography, spacing, and UI states instead of guessing.
- Preserve the existing architecture and navigation.
- Do not introduce unnecessary dependencies, databases, ViewModels, or architectural layers.
- Keep code comments and KDoc in English.
- Do not push, submit, or perform destructive Git operations without explicit approval.

## 3. Existing Architecture

- `MainActivity`: navigation graph.
- `HomeScreen`: displays and creates groups.
- `GroupScreen`: manages group members and expenses.
- `GroupStore`: stores groups, members, and expenses in memory.
- `SettlementCalculator`: calculates balances and transfers.

Keep the existing architecture and data flow.

## 4. Domain and Money Rules

- Money is stored as whole Toman using `Long`.
- Amounts must be positive integers.
- Never use `Double` or `Float` for money.
- Use UUID-based IDs for entities.
- Each expense is divided equally among its selected participants.
- Always associate members and expenses with the correct group using IDs, not names.

## 5. Main Implementation Requirements

Work primarily in:

`app/src/main/java/com/mse/expensesplit/ui/screens/GroupScreen.kt`

Before editing, inspect relevant source files, existing components, data flow, and `docs/DesignMapping.md`.

### Group Management
- New groups start without members.
- Users can add members.
- Member names cannot be empty or whitespace-only.
- Trim surrounding whitespace and show validation errors.

### Expense Form
Support expense title, amount, payer selection, and participant selection.

Validate all fields before saving:
- Title cannot be empty.
- Amount must be a valid positive integer.
- Payer and participants must belong to the current group.
- At least one participant is required.

Show clear validation errors. Never save invalid expenses. Reset the form only after successful registration.

### Expense List and Receipt
Display saved expenses with their title, amount, and payer.

The receipt must show registered expenses, total expenses, and settlement transfers.

Resolve member IDs to names and handle empty receipts and outstanding transfers correctly.

Always use the existing `SettlementCalculator` for settlement results.

## 6. Error Handling and Data Integrity

Handle invalid input, missing groups, and stale form state safely.

Prevent crashes, invalid saves, partial updates, and accidental changes to another group.

Revalidate data before saving an expense.

## 7. UI and Code Conventions

- Use Jetpack Compose and existing project conventions.
- Reuse existing components and theme tokens.
- Follow Figma for visual design and UI text.
- Avoid duplicate components and unnecessary abstractions.
- Keep changes focused; do not refactor unrelated code.

### Figma Design Reference

https://www.figma.com/community/file/1714242173389916229/

Before implementing UI changes, inspect the Figma design and follow its actual layouts, colors, typography, spacing, and components. Do not guess design specifications.

## 8. Testing and Verification

Run:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest