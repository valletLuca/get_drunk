### Objectifs pédagogiques


Les objectifs pédagogiques sont :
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
- envoi d’une notification toutes les 30 minutes afin de rappeler de changer de bar (barathon)
- l’application peut créer une boucle des bars pour votre prochain barathon


#### Interface


Lors du lancement de l’application, un pop up nous rappelle que l’abus d’alcool est dangereux pour la santé et que nous ne sommes en aucun cas responsable des actions des utilisateurs. 
Une fois dans l’application, la page principale est composée d’une roue ainsi qu’une barre de navigation qui permet de se déplacer vers l’historique des bars rendus par la roue.
Dans cet historique vous trouverez les informations suivantes sur les bars : 
- il y a combien de temps le bar a été visité
- l’image du bar 
- le nom du bar  


#### Actions du joueur


Les actions du joueur sont les suivantes : 
- Cliquer sur un bouton pour lancer la roue 
- Cliquer sur un bouton pour réinitialiser la localisation 
- Cliquer sur un bouton pour créer un circuit des bars du coin
- Resélectionner un bar dans l’historique
- Cliquer sur un bouton pour effacer l’historique 


### Scénarios


- Lors d’un barathon vous souhaitez changer de bar mais sans avoir à choisir ou à rechercher le prochain bar. Pas de soucis, GetDrunk est là pour ça. 
- Vous avez prévu un barathon avec vos amis et ils vous ont désignés pour faire le circuit de la soirée mais vous n'avez ni la motivation ni la connaissance. Pas de soucis, GetDrunk est là pour ça. 




### Contraintes de développement


- L’utilisation de Google Maps n’est pas ou peu possible (payant)
- L’application doit être utilisable sur mobile
- L’application doit contenir des informations de prévention contre les dangers (notamment ceux liés à l’alcool)


### Fonctionnalités et scénarios avancés


- L’application doit avoir une fonctionnalité de création de circuit, elle créer à partir de votre localisation de départ, votre temps de libre devant vous et le nombre de bar que vous souhaitez faire, un circuit complet des bars du coin.
- L’application vous envoie une notification toutes les X minutes (définis à l’avance) pour vous informer qu’il est temps de changer de bar avec l’adresse du prochain bar. 
- Ajouter des bars en favoris
- Faire une roulette avec les bars préférés de l’utilisateur
- Mettre des retours haptiques
