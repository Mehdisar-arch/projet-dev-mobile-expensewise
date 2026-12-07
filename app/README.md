# ExpenseWise — Application Android de gestion des dépenses personnelles

Projet réalisé dans le cadre du module **Développement Mobile** (EMSI, 2026-2027).

## Membres du groupe (Groupe 4)
- **Sarsar El Mehdi**
- **Mohib Walid**
- **Benbouziane Khalil**

## Fonctionnalités principales
- **Tableau de bord (`MainActivity`)** : Solde mensuel consolidé multi-devises, suivi du budget global, filtres par mois/catégorie, menu contextuel (`PopupMenu`) et logs de cycle de vie.
- **Transactions (`AddEditTransactionActivity`, `TransactionDetailActivity`)** : Ajout/modification avec validation, capture photo du ticket via `FileProvider`, détail et suppression confirmée par `AlertDialog`.
- **Catégories (`CategoryActivity`)** : CRUD complet avec contrôle d'unicité et protection contre la suppression si utilisée.
- **Budgets & Notifications (`BudgetActivity`, `NotificationHelper`)** : Budgets global et par catégorie avec alertes automatiques à 80 % et 100 %.
- **Statistiques (`StatsActivity`)** : Répartition par catégorie et partage par `Intent.ACTION_SEND`.
- **Convertisseur (`CurrencyActivity`, `CurrencyConverter`)** : Taux en direct via API REST JSON (`open.er-api.com`) avec cache hors-ligne et tests unitaires JUnit.
- **Paramètres (`SettingsActivity`, `DailyReminderReceiver`)** : Devise par défaut et rappel quotidien via `AlarmManager`.

## Livrables
- Code source complet Android Studio (Java / XML / Room)
- APK installable : `livrables/app-debug.apk`