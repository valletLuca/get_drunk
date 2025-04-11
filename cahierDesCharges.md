# Cahier des Charges
### Objectifs pédagogiques

Les objectifs pédagogiques du projet sont :
- la découverte des lieux de sociabilisation nocturne en milieu urbain
	l’application permet de découvrir de nouveaux endroits de sociabilisation et donc de nouvelles personnes pour possiblement élargir son cercle d’amis;
- de mieux connaître les bars et établissements à proximité 
	l’application peut proposer aux utilisateurs des bars dont ils ne connaissaient pas l'existence ou n’y sont tout simplement jamais allé; 
- d'adopter des comportements responsables en soirée 
	on rappelle aux utilisateurs que la consommation d’alcool doit être modérée, et que lorsqu'on boit on ne conduit pas ( l’utilisation des transports en commun est conseillé)
- de se familiariser avec les différents types de bars
	l’application peut proposer un bar qui peut se trouver en dehors des habitudes de l’utilisateur, ce qui amène à la découverte de bars dansant, à shot, karaoké, jeux de sociétés, …


#### Références

-[Lien vers google maps](https://www.google.fr/maps) 

-[Lien vers les alcooliques anonymes](https://alcooliques-anonymes.fr/)


### Description des fonctionnalités

Les fonctionnalités de l’application sont : 
- le tirage au sort d’un bar parmi les 10 bars les plus proche
- l’affichage des informations du bar (nom, adresse, heure d’ouverture, …)
- lien renvoyant vers la page google maps du bar
- affichage de l’historique des derniers bars choisis par la roulette 
- l’application peut créer une boucle des bars pour votre prochain barathon
- envoi d’une notification toutes les 30 minutes afin de rappeler de changer de bar (barathon)


### Interface de l’application
- **Message d’avertissement** :  
  Lors du lancement de l’application, une fenêtre pop-up informe l’utilisateur que **l’abus d’alcool est dangereux pour la santé** et précise que **l’éditeur de l’application décline toute responsabilité quant aux actions des utilisateurs**.
- **Navigation** :  
  Une barre de navigation située en bas de l’écran permet d’accéder aux sections suivantes :
  - **Accueil** (page principale)
  - **Historique**
  - **Création de circuit (Barathon)**
  - **Profil utilisateur**
- **Page principale (Accueil)** :  
  Cette page contient une **roue interactive**. Lorsque l’utilisateur la fait tourner, un bar est sélectionné aléatoirement. Un pop-up s’affiche alors, présentant les **informations du bar sélectionné** : nom, adresse, et photo. Un bouton permet ensuite d’ouvrir directement l’itinéraire vers ce bar dans **Google Maps**.
- **Page Historique** :  
  Cette section affiche les derniers bars sélectionnés par la roue, accompagnés de leur **nom** et **photo**.  
  Un bouton permet à l’utilisateur de **supprimer l’historique**.
- **Page Profil utilisateur** :  
  Cette page présente les **informations personnelles de l’utilisateur** : nom, prénom, nom d’utilisateur et adresse e-mail. Elle contient également :
  - Un bouton pour **modifier le mot de passe**
  - Un bouton pour **changer le nom d’utilisateur**
- **Page Barathon** :  
  Cette interface permet à l’utilisateur de **créer un circuit de bars** en spécifiant :
  - Une heure de départ
  - Un lieu de départ
  - Le **nombre de bars** à inclure dans le circuit
- **Page Paramètres** :  
  Accessible depuis la page principale, cette page permet d’**activer ou désactiver les notifications**.



#### Actions du joueur

Les actions du joueur sont les suivantes : 
- Cliquer sur un bouton pour lancer la roue 
- Cliquer sur un bouton pour réinitialiser la localisation 
- Cliquer sur un bouton pour créer un circuit avec des bars autour d'un lieu donné
- Cliquer sur un bouton pour effacer l’historique
- Peut modifier les paramètres de notifications
- Peut modifier la ditance des bars grâce à une slide bar


### Scénarios

- Lors d’un barathon vous souhaitez changer de bar mais sans avoir à choisir ou à rechercher le prochain bar. Pas de soucis, GetDrunk est là pour ça. 
- Vous avez prévu un barathon avec vos amis et ils vous ont désignés pour faire le circuit de la soirée mais vous n'avez ni la motivation ni la connaissance. En mettant le lieu de départ, l'heure prévue de départ et de fin, et le nombre de bars souhaités, GetDrunk vous créé un circuit et vous envoie une notification quand il est l'heure de changer de bar.


### Contraintes de développement

- L’utilisation de Google Maps n’est pas ou peu possible (payant)
- L’application doit être utilisable sur mobile
- L’application doit contenir des informations de prévention contre les dangers (notamment ceux liés à l’alcool)


### Fonctionnalités et scénarios avancés


- L’application doit avoir une fonctionnalité de création de circuit, elle créer à partir de votre localisation de départ, de la durée souhaitée et le nombre de bar que vous envisagé faire, un circuit de barathon avec des bars a proximité.
- L’application vous envoie une notification toutes les X minutes (définis à l’avance) pour vous informer qu’il est temps de changer de bar avec l’adresse du prochain bar. 
- Ajouter des bars en favoris
- Faire une roulette avec les bars préférés de l’utilisateur
- Mettre des retours haptiques lorque la roue tourne
- choisir les bars en fonction de leur type et thème (bar à shot, bar dansant, ...)
- un utilisateur doit attendre 15 minutes pour retourner la roue après l'avoir tournée