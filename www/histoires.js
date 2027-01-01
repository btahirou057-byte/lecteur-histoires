// Histoires livrées avec l'application. « 0:05 » : moment de la phrase dans le dessin animé du même nom.
(function (racine) {
  const LIVREES = [
    { id: 'soundiata-1', langue: 'fr', genre: 'legende', icone: '🦁', couleur: '#fdeec4', titre: 'Soundiata 1 : La prophétie', texte: `0:02 Narrateur : Il y a huit cents ans, au pays manding, vivait un roi juste et bon : Naré Maghan.
0:08 Narrateur : Un jour, il était assis sous le grand arbre de Niani, sa capitale.
0:14 Narrateur : Un chasseur inconnu arriva, avec un arc et un sac sur l'épaule.
0:19 Homme : Salut à toi, grand roi. Je viens te dire ce que j'ai vu dans mes cauris.
0:25 Narrateur : Il jeta les petits coquillages par terre, et il les regarda longtemps.
0:31 Homme : Deux chasseurs viendront avec une femme. Elle ne sera pas belle, mais tu dois l'épouser.
0:38 Homme : Son fils sera le plus grand roi que le Manding ait connu.
0:44 Narrateur : Loin de là, au pays de Do, un buffle géant attaquait les champs et les villages.
0:51 Narrateur : Le roi de Do promit une grande récompense à celui qui arrêterait la bête.
0:57 Narrateur : Deux frères chasseurs partirent à sa recherche.
1:02 Narrateur : Près d'une rivière, ils virent une vieille femme qui avait faim. Ils lui donnèrent à manger.
1:09 Femme : Vous avez bon cœur. Alors écoutez mon secret : le buffle, c'est moi.
1:15 Femme : Je vais vous dire comment me battre. Mais promettez-moi une chose.
1:21 Femme : Le roi vous dira de choisir une fille. Prenez celle dont tout le monde se moque. Elle s'appelle Sogolon.
1:29 Narrateur : Le lendemain, les deux frères trouvèrent le buffle, et ils réussirent à le battre.
1:36 Narrateur : Le roi de Do leur montra les plus belles filles du pays. Mais ils choisirent Sogolon.
1:43 Narrateur : Tout le monde se moqua d'eux.
1:47 Narrateur : Ils l'amenèrent jusqu'à Niani, chez le roi du Manding.
1:52 Narrateur : Alors Naré Maghan se souvint du chasseur et de ses cauris.
1:57 Homme : C'est elle. Je vais l'épouser.
2:01 Narrateur : Bientôt, un enfant allait naître. Son nom : Soundiata.
2:06 Narrateur : Mais cet enfant avait un secret, qui allait faire pleurer sa mère.` },
    { id: 'soundiata-2', langue: 'fr', genre: 'legende', icone: '👑', couleur: '#f7ddd6', titre: 'Soundiata 2 : L’enfant qui ne marchait pas', texte: `0:02 Narrateur : Ce jour-là, le ciel devint noir, et le tonnerre gronda. Soundiata venait de naître.
0:08 Narrateur : Tout le royaume fêta le fils du roi.
0:12 Narrateur : Mais une femme ne souriait pas : Sassouma, la première épouse.
0:17 Femme : Mon fils sera roi, pas celui de Sogolon !
0:21 Narrateur : Les années passèrent. À trois ans, les autres enfants couraient. Soundiata, lui, se traînait par terre.
0:29 Narrateur : À sept ans, il ne marchait toujours pas.
0:33 Femme : Regardez le futur grand roi ! Mon fils, lui, court comme une gazelle.
0:39 Narrateur : Sogolon essaya tous les remèdes. Mais rien ne changeait.
0:44 Narrateur : Le roi, inquiet, alla voir un vieux forgeron aveugle, qui connaissait les secrets.
0:50 Vieux : Grand roi, la graine est petite, mais elle devient un grand arbre. Sois patient.
0:57 Narrateur : Alors le roi appela son fils, et il lui fit un cadeau.
1:02 Homme : Mon fils, voici Balla Fasséké. Il sera ton griot et ton ami, toute ta vie.
1:08 Narrateur : Peu après, le roi mourut.
1:12 Narrateur : Sassouma mit son propre fils sur le trône. Et elle chassa Sogolon au fond de la cour.
1:19 Narrateur : Un jour, Sogolon n'avait plus de feuilles de baobab pour préparer le repas.
1:25 Narrateur : Elle en demanda un peu à Sassouma.
1:29 Femme : Mon fils les cueille lui-même pour moi. Le tien ne sait même pas marcher !
1:35 Narrateur : Toutes les femmes éclatèrent de rire. Sogolon rentra chez elle en pleurant.
1:41 Enfant : Maman, qu'est-ce que tu as ?
1:45 Femme : On s'est moqué de moi, mon fils. Parce que tu ne marches pas.
1:51 Enfant : Alors sèche tes larmes, maman. Aujourd'hui, je vais marcher !` },
    { id: 'soundiata', langue: 'fr', genre: 'legende', icone: '🏹', couleur: '#e6dff5', titre: 'Soundiata, l’histoire complète', texte: `Narrateur : Il y a huit cents ans, au pays manding, vivait un roi appelé Naré Maghan.
Narrateur : Un jour, un chasseur arriva devant lui.
Homme : Grand roi, une femme viendra chez toi. Elle ne sera pas belle, mais épouse-la. Son fils sera le plus grand des rois.
Narrateur : Peu après, deux chasseurs amenèrent une jeune femme nommée Sogolon. Le roi se souvint de ces paroles, et il l'épousa.
Narrateur : Sogolon eut un fils. On l'appela Soundiata.
Narrateur : Mais à sept ans, l'enfant ne marchait toujours pas. Il se traînait par terre.
Narrateur : La première femme du roi, Sassouma, était jalouse. Elle voulait que son propre fils devienne roi.
Femme : Regardez ce futur roi ! Il ne tient même pas debout !
Narrateur : Puis le roi mourut. Le fils de Sassouma prit le trône, et Sogolon resta seule avec ses enfants.
Narrateur : Un jour, Sogolon demanda à Sassouma un peu de feuilles de baobab pour cuisiner.
Femme : Mon fils va les cueillir pour moi. Le tien n'est bon qu'à rester assis !
Narrateur : Sogolon rentra chez elle en pleurant.
Enfant : Maman, ne pleure pas. Aujourd'hui, je vais marcher.
Narrateur : Soundiata demanda au forgeron une énorme barre de fer. Il fallut plusieurs hommes pour la porter.
Narrateur : L'enfant posa ses deux mains dessus. Il trembla. Il poussa de toutes ses forces.
Narrateur : La barre de fer se plia comme un arc. Et Soundiata se leva !
Enfant : Maman, je suis debout !
Narrateur : Il marcha jusqu'au baobab, l'arracha, et le planta devant la case de sa mère.
Enfant : Voilà, maman. Maintenant, les autres viendront chercher leurs feuilles chez toi.
Narrateur : Depuis ce jour, tout le monde l'admira. Mais Sassouma eut peur, et elle voulut sa mort.
Femme : Mon fils, nous devons partir loin d'ici. Un jour, tu reviendras.
Narrateur : Ils marchèrent longtemps, de royaume en royaume. Soundiata grandit en exil. Il devint un grand chasseur et un guerrier courageux.
Narrateur : Pendant ce temps, un roi terrible attaqua le Manding. Il s'appelait Soumaoro, le roi sorcier du Sosso.
Homme : Je suis Soumaoro ! Aucune arme ne peut me blesser !
Narrateur : Il brûla les villages, et le peuple souffrait. Alors des messagers partirent chercher Soundiata.
Homme : Soundiata, le Manding t'attend. Reviens nous sauver !
Narrateur : Sogolon était vieille et malade. Elle mourut avant le départ. Soundiata pleura sa mère, puis il monta sur son cheval.
Homme : Maman, je tiendrai ta promesse. Je rentre chez nous.
Narrateur : Sur la route, des rois amis le rejoignirent avec leurs cavaliers et leurs archers.
Narrateur : Mais comment battre un sorcier ? Sa sœur connaissait le secret de Soumaoro.
Femme : Mon frère, une seule chose peut lui enlever sa force : l'ergot d'un coq blanc.
Narrateur : Soundiata l'attacha au bout d'une flèche.
Narrateur : Vers 1235, les deux armées se rencontrèrent à Kirina. La terre tremblait sous les chevaux.
Narrateur : Soundiata vit Soumaoro au loin. Il tendit son arc, et il tira.
Narrateur : La flèche toucha à peine l'épaule du sorcier. Aussitôt, il perdit ses pouvoirs.
Narrateur : Soumaoro s'enfuit vers la montagne de Koulikoro. Personne ne le revit jamais.
Narrateur : Soundiata réunit tous les peuples. Ensemble, ils décidèrent de vivre en paix, avec les mêmes lois.
Homme : Plus jamais nos peuples ne se feront la guerre. Nous sommes une seule famille.
Narrateur : Ainsi naquit l'empire du Mali, l'un des plus grands empires d'Afrique.
Narrateur : Et l'enfant qui ne marchait pas devint Soundiata Keïta, le lion du Manding.` },
    { id: 'yacouba', langue: 'fr', genre: 'vraie', icone: '🌳', couleur: '#dff0d6', titre: 'L’homme qui arrêta le désert', texte: `0:02 Enfant : Grand-père, raconte-moi une histoire vraie !
0:06 Vieux : D'accord, mon petit. Je vais te parler de Yacouba Sawadogo, l'homme qui a arrêté le désert.
0:15 Narrateur : Yacouba était un paysan du nord du Burkina Faso. Il ne savait ni lire ni écrire.
0:23 Narrateur : Au début des années 1980, la pluie ne venait plus. La terre était devenue dure comme la pierre. Beaucoup de familles quittaient leur village.
0:35 Enfant : Et lui, il est parti aussi ?
0:38 Vieux : Non. Lui, il est resté.
0:41 Narrateur : Il reprit une vieille méthode des anciens, appelée le zaï. Avant la pluie, il creusait de petits trous dans la terre sèche, et il y mettait du fumier.
0:54 Narrateur : Quand la pluie tombait, l'eau restait dans les trous. Alors les graines pouvaient pousser.
1:02 Narrateur : Au début, des gens se moquaient de lui. Ils ne comprenaient pas pourquoi il travaillait en pleine saison sèche.
1:11 Narrateur : Mais le mil poussa. Puis des arbres poussèrent aussi. Yacouba les protégea, année après année.
1:20 Narrateur : Là où il n'y avait que de la terre morte, une forêt est née, avec plus de soixante espèces d'arbres et d'arbustes.
1:30 Enfant : Une forêt, dans le désert ?
1:33 Vieux : Oui, mon petit. Et il a montré sa méthode aux autres paysans.
1:40 Narrateur : En 2018, il reçut en Suède un grand prix, qu'on appelle le prix Nobel alternatif. À son retour, son pays l'accueillit en héros.
1:52 Narrateur : Yacouba Sawadogo est mort le 3 décembre 2023, à 77 ans. Sa méthode continue de nourrir des familles.
2:02 Enfant : Moi aussi, je veux planter un arbre !
2:06 Vieux : Commence demain, mon petit. Même une grande forêt commence par un petit trou.` },
    { id: 'portail', langue: 'fr', genre: 'conte', icone: '🚪', couleur: '#d8eaf6', titre: 'Le vieux au portail', texte: `0:01 Narrateur : Ousmane était devenu un homme très riche.
0:06 Narrateur : Un matin, un vieux arriva devant sa villa.
0:10 Vieux : Bonjour mon fils. Je cherche Ousmane.
0:15 Homme : C'est moi. Qui es-tu ? Je n'ai pas d'argent à donner !
0:21 Vieux : Je ne veux pas d'argent. Je veux seulement te voir.
0:27 Homme : Va-t'en ! Tu salis mon portail.
0:32 Vieux : D'accord. Mais garde cette photo.
0:37 Narrateur : Sur la photo, il y avait un enfant devant une école.
0:42 Homme : Mais c'est moi ! Et c'est toi qui payais mon école !
0:48 Vieux : Oui. J'ai vendu mes vaches pour toi.
0:53 Homme : Pardon, papa. Entre, cette maison est à toi.
0:59 Narrateur : N'oublie jamais celui qui t'a aidé.` },
    { id: 'awa', langue: 'fr', genre: 'conte', icone: '⭐', couleur: '#e6dff5', titre: 'Awa et la petite étoile', texte: `0:01 Narrateur : Il était une fois une petite fille qui s'appelait Awa.
0:06 Narrateur : Un soir, une étoile tomba du ciel.
0:11 Enfant : Oh, une petite étoile ! Pourquoi tu pleures ?
0:16 Narrateur : L'étoile avait perdu sa lumière.
0:21 Femme : Bonsoir Awa. Je suis la fée de la forêt.
0:26 Enfant : Bonne fée, comment l'aider ?
0:31 Femme : Dis-lui un mot gentil.
0:35 Enfant : Petite étoile, tu es la plus belle !
0:41 Vieux : Bravo Awa ! Un bon cœur éclaire le monde.
0:46 Narrateur : Et depuis, l'étoile brille au-dessus de sa maison.` },
  ];
  if (typeof module !== 'undefined') module.exports = LIVREES;
  else racine.HistoiresLivrees = LIVREES;
})(this);
