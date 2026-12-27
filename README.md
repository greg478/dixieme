<img src="captures/logo.png" alt="Logo de Dixième" width="96">

# Dixième

La carte de fidélité en papier, remplacée par un QR code. Le client présente sa carte à la webcam, le commerçant ajoute un point, et le dixième passage est récompensé.


[Voir la vidéo de démonstration (50 secondes)](https://youtu.be/-_cAOFoRPuU)


![Le tableau de bord](captures/stats.png)

## Fonctionnalités

- **Scan** : lecture du QR code avec la webcam, ajout d'un point, remise de la récompense à 10 points
- **Nouveau client** : création d'une carte avec un QR code unique, à imprimer ou à enregistrer en PNG
- **Clients** : recherche, points et historique de chaque client
- **Tableau de bord** : passages de la semaine, récompenses données, clients proches de leur récompense

![La liste des clients](captures/clients.png)

## Technologies

| Rôle | Outil |
|---|---|
| Langage | Java 21 |
| Interface | JavaFX, FXML et CSS |
| Base de données | SQLite |
| QR codes | ZXing |
| Webcam | webcam-capture |
| Build | Maven |
| Maquettes | Figma |

## Lancer le projet

Il faut Java 21, Maven et une webcam pour l'écran Scan.

```
git clone https://github.com/greg478/dixieme.git
cd dixieme
mvn javafx:run
```

Pour essayer avec 48 clients fictifs, dans une base séparée et recréée à chaque lancement :

```
mvn javafx:run -Djavafx.args=demo
```

## Architecture

| Package | Rôle |
|---|---|
| `modele` | Les données : client, historique, statistiques |
| `donnees` | La connexion SQLite et toutes les requêtes SQL |
| `metier` | La façade, seul lien entre les écrans et la base |
| `vue` | Les contrôleurs JavaFX et la lecture de la webcam |

Quelques choix techniques :

- **Transactions** : un point et son passage sont enregistrés ensemble, ou pas du tout.
- **Requêtes préparées** : aucune valeur n'est collée dans le SQL, ce qui évite les injections.
- **QR code aléatoire** : il contient un identifiant, jamais le nom ni l'e-mail du client.
- **Webcam dans un thread à part** : la fenêtre reste fluide pendant le scan.

## À propos

Projet personnel de Greg, étudiant en informatique à la HE2B ESI, à Bruxelles : maquettes, développement et vidéo. Une partie du code a été écrite avec l'aide d'une IA.

La police [Inter](https://rsms.me/inter/) est distribuée sous licence SIL Open Font License.
