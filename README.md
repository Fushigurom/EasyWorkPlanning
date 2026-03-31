# EasyWork Planning — Widget Android

Application Android native développée en Java permettant de consulter 
son planning de travail Easy@Work directement depuis l'écran d'accueil 
du téléphone sous forme de widget.

![Screenshot_2026-04-01-00-25-49-005_com miui home-edit](https://github.com/user-attachments/assets/c99cad89-381d-4ffc-97c0-7fb8ea11146e)

## Fonctionnalités

- Connexion au site Easy@Work via WebView intégrée
- Récupération automatique du token d'authentification JWT
- Appels à l'API REST Easy@Work pour récupérer les shifts à venir
- Affichage du planning dans l'application (liste des shifts du mois)
- Widget écran d'accueil affichant :
  - Le prochain shift (jour, date, horaires)
  - Le nombre de jours avant le prochain shift (Aujourd'hui / Demain / Dans X jours)
  - Le shift suivant en format compact
  - Design Glassmorphism avec fond semi-transparent et barre de couleur
- Mise à jour automatique du widget toutes les 30 minutes
- Gestion automatique du fuseau horaire (UTC → heure locale)
- Reconnexion automatique si le token expire

## Stack technique

- **Langage** : Java
- **Minimum SDK** : API 28 (Android 9)
- **HTTP** : OkHttp 4.12.0
- **Parsing** : org.json
- **Authentification** : JWT Bearer Token via WebView
- **Stockage local** : SharedPreferences
- **Widget** : AppWidgetProvider + RemoteViews

## Architecture
```
LoginActivity     → WebView pour la connexion + récupération du token JWT
MainActivity      → Appel API + affichage de la liste des shifts
PlanningWidget    → Widget écran d'accueil avec le prochain shift
```

## Installation

1. Clone le dépôt
2. Ouvre le projet dans Android Studio
3. Dans `local.properties`, ajoute :
```
customer_id=TON_CUSTOMER_ID
employee_id=TON_EMPLOYEE_ID
```
4. Lance l'app sur ton téléphone
5. Connecte-toi avec tes identifiants Easy@Work
6. Ajoute le widget sur ton écran d'accueil

## Sécurité

Les identifiants personnels (customer ID, employee ID) sont stockés 
dans `local.properties` qui n'est pas versionné sur GitHub.
Le token JWT est stocké localement dans les SharedPreferences 
et n'est jamais transmis à des tiers.

## Auteur

Evan Saulnier — BTS SIO SLAM — Lycée CCI de Nîmes
