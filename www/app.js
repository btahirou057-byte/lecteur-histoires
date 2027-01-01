(function () {
  const { VOIX, analyser, morceaux, placer, cleVoix: cleLigne, genreVoix, choisirVoix } = window.Histoire;
  const tts = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.TextToSpeech;
  const natif = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.VideoVoix;
  const $ = (id) => document.getElementById(id);

  let T = window.Langues[lire('langue')] || window.Langues.fr;
  let mode = lire('mode') === 'video' ? 'video' : 'histoire';
  let miennes = lireMiennes();   // histoires ajoutées : [{ id, titre, texte }]
  let ouverte = null;   // histoire de la liste qu'on écoute ou qu'on modifie ; sans elle, la liste est affichée
  let etat = 'arret';   // 'arret' | 'lecture' | 'pause'
  let lignes = [];
  let ligne = 0;
  let morceau = 0;
  let tour = 0;         // change à chaque pause ou arrêt : les anciennes lectures sont ignorées
  let voixTel = [];     // voix installées sur le téléphone ; « indice » est ce qu'attend le module

  let video = null;     // { chemin, duree } : la vidéo choisie
  let creee = '';       // chemin de la dernière vidéo créée
  let occupe = false;   // création d'une vidéo en cours
  let mesVoix = {};     // répliques enregistrées par une vraie personne : clé -> { fichier, duree }
  let rang = 0;         // réplique montrée dans le studio
  let micro = false;    // le micro écoute

  $('histoire').value = mode === 'video' ? lire('texte-video') || '' : '';
  $('vitesse').value = lire('vitesse') || '1';
  appliquerLangue();
  afficherVitesse();
  chargerVoix();
  chargerMesVoix();

  function lire(cle) { try { return localStorage.getItem(cle); } catch (e) { return null; } }
  function garder(cle, valeur) { try { localStorage.setItem(cle, valeur); } catch (e) { /* stockage indisponible */ } }

  // Les textes de l'ancienne version (histoire, film, publicité) entrent dans la liste : rien n'est perdu.
  function lireMiennes() {
    try {
      const liste = JSON.parse(lire('mesHistoires'));
      if (Array.isArray(liste)) return liste;
    } catch (e) { /* liste illisible */ }
    return ['histoire', 'texte-film', 'texte-pub']
      .map((cle) => ({ id: cle, titre: '', texte: lire(cle) || '' }))
      .filter((h) => h.texte.trim());
  }
  function garderMiennes() { garder('mesHistoires', JSON.stringify(miennes)); }
  function estMienne(h) { return miennes.includes(h); }
  function titreDe(h) {
    if (h.titre.trim()) return h.titre;
    const debut = (analyser(h.texte, 'video')[0] || { texte: '' }).texte;
    return debut.length > 40 ? debut.slice(0, 38).trim() + '…' : debut || T.sansTitre;
  }

  function mots() { return T.modes[mode]; }

  function afficherVitesse() {
    $('valeur').textContent = '×' + Number($('vitesse').value).toFixed(1).replace('.', ',');
  }

  function appliquerLangue() {
    const code = Object.keys(window.Langues).find((c) => window.Langues[c] === T);
    $('langue').value = code;
    document.documentElement.lang = code;
    document.documentElement.dir = T.sens;
    document.querySelectorAll('[data-texte]').forEach((el) => { el.textContent = T[el.dataset.texte]; });
    document.querySelectorAll('[data-mot]').forEach((el) => { el.textContent = mots()[el.dataset.mot]; });
    document.querySelectorAll('[data-mode]').forEach((el) => {
      el.textContent = T.modes[el.dataset.mode].nom;
      el.setAttribute('aria-pressed', String(el.dataset.mode === mode));
    });
    $('histoire').placeholder = mots().modele;
    document.body.classList.toggle('video', mode === 'video');
    $('choixVideo').hidden = mode !== 'video';
    compterVoix();
    if (video) $('choisir').textContent = T.changerVideo;
    $('ajouter').textContent = '+ ' + T.ajouter;
    $('titreHistoire').placeholder = T.titreHistoire;
    montrerListe();
    boutons();
    sensTexte();
  }

  // « Mes histoires » : la liste, ou l'histoire qu'on écrit.
  function montrerListe() {
    const liste = mode === 'histoire' && !ouverte;
    document.body.classList.toggle('liste', liste);
    $('histoires').hidden = !liste;
    $('titre').hidden = $('ecriture').hidden = liste;
    $('titreHistoire').hidden = $('supprimer').hidden = mode === 'video';
    $('plus').hidden = mode !== 'video';
    $('modifier').textContent = mode === 'video' ? mots().modifier : T.mesHistoires;
    $('modifier').hidden = mode === 'video' ? $('modifier').hidden : liste;
    if (liste) afficherCartes();
  }

  function bouton(texte, action) {
    const b = document.createElement('button');
    b.textContent = texte;
    b.onclick = action;
    return b;
  }

  function afficherCartes() {
    const code = $('langue').value;
    const livrees = window.HistoiresLivrees.filter((h) => h.langue === code);
    $('cartes').textContent = '';
    for (const h of [...miennes, ...livrees]) {
      const carte = document.createElement('div');
      carte.className = 'carte';
      const icone = document.createElement('div');
      icone.className = 'icone';
      icone.textContent = h.icone || '📖';
      icone.style.background = h.couleur || '#efe8d6';
      const texte = document.createElement('div');
      texte.className = 'texte';
      texte.dir = 'auto';
      const titre = document.createElement('b');
      titre.textContent = titreDe(h);
      const genre = document.createElement('small');
      genre.textContent = T[h.genre || 'perso'];
      texte.append(titre, genre);
      const ecoute = bouton('', () => ecouterHistoire(h));
      ecoute.className = 'ecoute';
      ecoute.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5l12 7-12 7z"/></svg>';
      ecoute.setAttribute('aria-label', T.ecouterHistoire + ' ' + titreDe(h));
      const bas = document.createElement('div');
      bas.className = 'bas';
      if (estMienne(h)) bas.append(bouton(T.modifierHistoire, () => ecrire(h)));
      // Seul un texte avec des temps (« 0:05 ») va avec un dessin animé.
      if (analyser(h.texte, 'video').some((l) => l.debut !== undefined)) bas.append(bouton(T.mettreVoix, () => versVideo(h)));
      carte.append(icone, texte, ecoute);
      if (bas.childElementCount) carte.append(bas);
      $('cartes').append(carte);
    }
  }

  function ecrire(h) {
    ouverte = h;
    $('titreHistoire').value = h.titre;
    $('histoire').value = h.texte;
    dire('');
    sensTexte();
    montrerListe();
  }

  function ecouterHistoire(h) {
    ecrire(h);
    $('lire').onclick();
  }

  function versVideo(h) {
    const ancien = lire('texte-video') || '';
    if (ancien.trim() && ancien !== h.texte && !confirm(T.remplacerVideo)) return;
    garder('texte-video', h.texte);
    changerMode('video');
  }

  // Une histoire ajoutée mais restée vide ne reste pas dans la liste.
  function fermer() {
    miennes = miennes.filter((h) => h.texte.trim() || h.titre.trim());
    ouverte = null;
  }

  function versListe() {
    arreter();
    dire('');
    fermer();
    montrerLecture(false);
    montrerListe();
  }

  // Case vide : sens de la langue choisie, sinon l'exemple arabe a ses points du mauvais côté.
  function sensTexte() { $('histoire').dir = $('histoire').value ? 'auto' : T.sens; }

  // La synthèse met parfois quelques secondes à démarrer : on réessaie.
  async function chargerVoix(essai = 0) {
    if (!tts) return;
    try {
      const { voices } = await tts.getSupportedVoices();
      voixTel = voices.map((v, indice) => ({ ...v, indice }));
    } catch (e) { voixTel = []; }
    if (!voixTel.length && essai < 5) setTimeout(() => chargerVoix(essai + 1), 1000);
    afficherVoix();
  }

  const codeLangue = () => T.voix.slice(0, 2);

  // Les voix de la langue choisie, celles qui marchent sans internet d'abord.
  function voixDeLaLangue() {
    return voixTel
      .filter((v) => v.lang.toLowerCase().startsWith(codeLangue()))
      .sort((a, b) => Number(b.localService) - Number(a.localService));
  }

  const cleVoix = (role) => `voix-${codeLangue()}-${role}`;

  // La voix choisie à la main pour un personnage, sinon une voix d'homme ou de femme selon le personnage.
  function voixDe(role, rang = 0) {
    const choisie = lire(cleVoix(role));
    const manuelle = voixDeLaLangue().find((v) => v.voiceURI === choisie);
    if (manuelle) return { voix: manuelle, sure: genreVoix(manuelle) === VOIX[role].genre };
    return choisirVoix(voixTel, role, T.voix, rang);
  }

  function afficherVoix() {
    const dispo = voixDeLaLangue();
    $('compte').textContent = T.trouvees + dispo.length;
    $('liste').textContent = '';
    for (const role of Object.keys(VOIX)) {
      const rang = document.createElement('div');
      rang.className = 'role';
      const nom = document.createElement('label');
      nom.textContent = T.noms[role];
      const choix = document.createElement('select');
      dispo.forEach((v, i) => choix.add(new Option(T.voixNo + (i + 1) + (T[genreVoix(v)] || '') + (v.localService ? '' : T.internet), v.voiceURI)));
      if (dispo.length) choix.value = voixDe(role).voix.voiceURI;
      choix.onchange = () => { garder(cleVoix(role), choix.value); essayer(role); };
      const ecoute = document.createElement('button');
      ecoute.textContent = '▶\uFE0E';
      ecoute.setAttribute('aria-label', T.lire + ' ' + T.noms[role]);
      ecoute.onclick = () => essayer(role);
      rang.append(nom, choix, ecoute);
      $('liste').append(rang);
    }
  }

  // Fait entendre la phrase d'exemple du personnage.
  async function essayer(role) {
    arreter();
    await taire();
    dire('');
    const exemples = analyser(T.modes.histoire.modele);
    const exemple = exemples.find((l) => l.nom === role) || exemples[0];
    const monTour = tour;
    try { await parler(exemple.texte, role); } catch (e) { if (monTour === tour) dire(T.echec); }
  }

  function dire(message) {
    $('message').textContent = message || '';
    $('message').hidden = !message;
  }

  function reglages(role, rang) {
    const choix = tts ? voixDe(role, rang) : { sure: false };
    const voix = choix.sure ? VOIX[role] : VOIX[role].secours;
    return { choix, voix, rate: voix.vitesse * Number($('vitesse').value) };
  }

  function parler(texte, role, rang = 0) {
    const { choix, voix, rate } = reglages(role, rang);
    if (tts) {
      const demande = { text: texte, lang: T.voix, rate, pitch: voix.hauteur, volume: 1.0 };
      if (choix.voix) demande.voice = choix.voix.indice;
      return tts.speak(demande);
    }
    // Hors Android (essai dans un navigateur)
    return new Promise((resolve, reject) => {
      const u = new SpeechSynthesisUtterance(texte);
      u.lang = T.voix; u.rate = rate; u.pitch = voix.hauteur;
      u.onend = resolve; u.onerror = reject;
      speechSynthesis.speak(u);
    });
  }

  function taire() {
    tour++;
    if (tts) return tts.stop().catch(() => {});
    if (window.speechSynthesis) speechSynthesis.cancel();
    return Promise.resolve();
  }

  function surligner() {
    document.querySelectorAll('.ligne').forEach((el, i) => {
      el.classList.toggle('active', i === ligne);
      if (i === ligne) el.scrollIntoView({ block: 'center', behavior: 'smooth' });
    });
  }

  function boutons() {
    $('lire').disabled = etat === 'lecture' || occupe;
    $('lire').querySelector('span').textContent = mode === 'video' ? T.creer : etat === 'pause' ? T.reprendre : T.lire;
    $('pause').disabled = etat !== 'lecture';
    $('arreter').disabled = etat === 'arret';
  }

  function montrerLecture(oui) {
    $('saisie').hidden = oui;
    $('lecture').hidden = !oui;
    $('modifier').hidden = !oui;
  }

  function lireTexte() {
    // Une histoire livrée porte les temps du dessin animé : ils ne sont pas lus.
    lignes = analyser($('histoire').value, /^\s*\d+:\d\d\s/.test($('histoire').value) ? 'video' : mode);
    // Deux personnages du même genre (Ibrahim et Moussa) reçoivent deux voix différentes.
    const connus = {};
    for (const l of lignes) {
      const liste = connus[l.nom] = connus[l.nom] || [];
      const qui = l.affiche || '';
      if (!liste.includes(qui)) liste.push(qui);
      l.rang = liste.indexOf(qui);
    }
  }

  function preparer() {
    lireTexte();
    $('lecture').textContent = '';
    lignes.forEach((l, i) => {
      const div = document.createElement('div');
      div.className = 'ligne';
      div.dir = 'auto';
      div.textContent = l.texte;   // le nom du personnage choisit la voix, il n'est pas affiché
      div.onclick = () => commencer(i);   // toucher une ligne : lire à partir d'ici
      $('lecture').append(div);
    });
    ligne = 0;
    morceau = 0;
  }

  async function commencer(depuis) {
    await taire();
    if (depuis !== undefined) { ligne = depuis; morceau = 0; }
    etat = 'lecture';
    dire('');
    boutons();
    const monTour = tour;
    while (ligne < lignes.length) {
      surligner();
      const parties = morceaux(lignes[ligne].texte);
      while (morceau < parties.length) {
        try {
          await parler(parties[morceau], lignes[ligne].nom, lignes[ligne].rang);
        } catch (e) {
          if (monTour !== tour) return;
          etat = 'pause';
          boutons();
          dire(T.echec);
          return;
        }
        if (monTour !== tour) return;
        morceau++;
      }
      morceau = 0;
      ligne++;
    }
    arreter();
  }

  function arreter() {
    taire();
    etat = 'arret';
    ligne = 0;
    morceau = 0;
    document.querySelectorAll('.ligne.active').forEach((el) => el.classList.remove('active'));
    boutons();
  }

  function travail(texte) {
    $('travail').textContent = texte;
    $('travail').hidden = !texte;
  }

  const adresse = (chemin) => window.Capacitor.convertFileSrc(chemin);

  $('choisir').onclick = async () => {
    if (!natif) return dire(T.telephone);
    dire('');
    $('choisir').disabled = true;
    try {
      const r = await natif.choisir();
      if (r.chemin) {
        video = r;
        $('source').src = adresse(r.chemin);
        $('source').hidden = false;
        $('choisir').textContent = T.changerVideo;
      }
    } catch (e) {
      video = null;
      $('source').hidden = true;
      dire(T.videoIllisible);
    }
    $('choisir').disabled = false;
  };

  // Chaque réplique devient un fichier de voix, puis le téléphone les pose sur la vidéo.
  async function creerVideo() {
    if (!natif) return dire(T.telephone);
    if (!video) return dire(T.pasDeVideo);
    lireTexte();
    if (!lignes.length) return dire(mots().vide);
    const parties = lignes.flatMap((l) => mesVoix[cleLigne(l)] ? [{ debut: l.debut, son: mesVoix[cleLigne(l)] }]
      : morceaux(l.texte).map((texte, i) => ({ ...l, texte, debut: i ? undefined : l.debut })));
    occupe = true;
    dire('');
    $('source').pause();
    boutons();
    document.querySelectorAll('#saisie button, #saisie select, #saisie textarea').forEach((el) => { el.disabled = true; });
    await taire();
    try {
      const voix = [];
      for (const [i, p] of parties.entries()) {
        travail(T.creation + (i + 1) + ' / ' + parties.length);
        if (p.son) { voix.push({ ...p.son, debut: p.debut }); continue; }
        const r = reglages(p.nom, p.rang);
        const son = await natif.dire({ texte: p.texte, langue: T.voix, voix: r.choix.voix ? r.choix.voix.voiceURI : '', hauteur: r.voix.hauteur, vitesse: r.rate, numero: i });
        voix.push({ ...son, debut: p.debut });
      }
      travail(T.montage);
      const { debuts, total } = placer(voix, video.duree);
      const r = await natif.assembler({ video: video.chemin, total, voix: voix.map((v, i) => ({ fichier: v.fichier, debut: debuts[i] })) });
      creee = r.chemin;
      $('finie').src = adresse(r.chemin);
      $('ou').textContent = (r.galerie ? T.dansGalerie : T.pasGalerie) + (total > video.duree + 0.5 ? ' ' + T.recommence : '');
      $('saisie').hidden = true;
      $('resultat').hidden = false;
      $('modifier').hidden = false;
    } catch (e) {
      dire(T.echecVideo + (e && e.message || ''));
    }
    occupe = false;
    travail('');
    document.querySelectorAll('#saisie button, #saisie select, #saisie textarea').forEach((el) => { el.disabled = false; });
    boutons();
  }

  // ---- Studio : lire soi-même chaque phrase, affichée en grand ----

  async function chargerMesVoix() {
    if (!natif || !natif.mesVoix) return;
    try {
      const { voix } = await natif.mesVoix();
      for (const v of voix) mesVoix[v.cle] = v;
    } catch (e) { /* aucune voix gardée */ }
    compterVoix();
  }

  function compterVoix() {
    const toutes = analyser($('histoire').value, 'video');
    const faites = toutes.filter((l) => mesVoix[cleLigne(l)]).length;
    $('maVoix').textContent = T.maVoix + (toutes.length ? ` (${faites} / ${toutes.length})` : '');
  }

  function etatVoix(texte, non) {
    $('etatVoix').textContent = texte;
    $('etatVoix').classList.toggle('non', Boolean(non));
  }

  function montrerPhrase() {
    const l = lignes[rang];
    const faite = Boolean(mesVoix[cleLigne(l)]);
    $('numero').textContent = `${rang + 1} / ${lignes.length}`;
    $('qui').textContent = l.affiche || T.noms[l.nom];
    $('phrase').textContent = l.texte;
    $('phrase').style.fontSize = l.texte.length > 160 ? '1.1em' : l.texte.length > 80 ? '1.35em' : '';
    $('parler').textContent = micro ? T.arreterMicro : faite ? T.refaire : T.parler;
    $('parler').classList.toggle('rouge', micro);
    $('ecouter').disabled = $('effacer').disabled = micro || !faite;
    $('avant').disabled = micro || rang === 0;
    $('apres').disabled = micro || rang === lignes.length - 1;
    $('terminer').disabled = micro;
    etatVoix(micro ? T.jecoute : faite ? T.enregistree : T.pasEnregistree, micro);
  }

  function allerPhrase(n) { $('son').pause(); rang = n; montrerPhrase(); }

  $('maVoix').onclick = () => {
    if (!natif) return dire(T.telephone);
    lireTexte();
    if (!lignes.length) return dire(mots().vide);
    dire('');
    taire();
    $('source').pause();
    const reste = lignes.findIndex((l) => !mesVoix[cleLigne(l)]);
    $('saisie').hidden = true;
    $('studio').hidden = false;
    document.body.classList.add('studio');
    allerPhrase(reste < 0 ? 0 : reste);
  };

  $('parler').onclick = async () => {
    $('parler').disabled = true;
    $('son').pause();
    try {
      if (!micro) {
        await natif.enregistrer({ cle: cleLigne(lignes[rang]) });
        micro = true;
        montrerPhrase();
      } else {
        micro = false;
        const v = await natif.arreterMicro();
        if (v.fichier) mesVoix[v.cle] = v;
        montrerPhrase();
        if (!v.fichier) etatVoix(T.rienEntendu, true);
      }
    } catch (e) {
      micro = false;
      montrerPhrase();
      etatVoix(e && e.code === 'REFUS' ? T.microRefuse : T.microEchec, true);
    }
    $('parler').disabled = false;
  };

  $('ecouter').onclick = () => {
    const v = mesVoix[cleLigne(lignes[rang])];
    $('son').src = adresse(v.fichier) + '?t=' + Date.now();   // sinon l'ancienne prise est rejouée
    $('son').play().catch(() => etatVoix(T.microEchec, true));
  };
  $('effacer').onclick = async () => {
    const cle = cleLigne(lignes[rang]);
    $('son').pause();
    await natif.effacerVoix({ cle });
    delete mesVoix[cle];
    montrerPhrase();
  };
  $('avant').onclick = () => allerPhrase(rang - 1);
  $('apres').onclick = () => allerPhrase(rang + 1);
  $('terminer').onclick = () => {
    $('son').pause();
    $('studio').hidden = true;
    $('saisie').hidden = false;
    document.body.classList.remove('studio');
    compterVoix();
  };

  $('partager').onclick = () => natif.partager({ chemin: creee }).catch((e) => dire(e.message));

  $('lire').onclick = () => {
    if (mode === 'video') return creerVideo();
    if (etat === 'pause') return commencer();
    preparer();
    if (!lignes.length) return dire(mots().vide);
    montrerLecture(true);
    commencer(0);
  };

  // Android ne sait pas suspendre une voix : la reprise relit la ligne en cours depuis son début.
  $('pause').onclick = () => {
    taire();
    etat = 'pause';
    boutons();
  };

  document.querySelectorAll('[data-mode]').forEach((el) => {
    el.onclick = () => {
      if (el.dataset.mode !== mode) changerMode(el.dataset.mode);
      else if (mode === 'histoire') versListe();
    };
  });

  function changerMode(nouveau) {
    arreter();
    mode = nouveau;
    fermer();
    garder('mode', mode);
    $('histoire').value = mode === 'video' ? lire('texte-video') || '' : '';
    $('modifier').hidden = true;
    dire('');
    appliquerLangue();
    $('saisie').parentElement.scrollTop = 0;
  }

  $('ajouter').onclick = () => {
    const h = { id: String(Date.now()), titre: '', texte: '' };
    miennes.unshift(h);
    ecrire(h);   // gardée dès qu'on écrit quelque chose
  };
  $('titreHistoire').oninput = () => { ouverte.titre = $('titreHistoire').value; garderMiennes(); };
  $('supprimer').onclick = () => {
    if ((ouverte.texte.trim() || ouverte.titre.trim()) && !confirm(T.supprimerSur)) return;
    miennes = miennes.filter((h) => h !== ouverte);
    garderMiennes();
    versListe();
  };

  $('arreter').onclick = arreter;
  $('regler').onclick = () => {
    $('voix').hidden = !$('voix').hidden;
    if (!$('voix').hidden) chargerVoix();
  };
  $('installer').onclick = () => { if (tts) tts.openInstall(); };
  $('langue').onchange = () => {
    arreter();
    T = window.Langues[$('langue').value];
    garder('langue', $('langue').value);
    dire('');
    appliquerLangue();
    afficherVoix();
    boutons();
  };
  $('modifier').onclick = () => {
    if (mode === 'histoire') return versListe();
    arreter(); dire(''); $('finie').pause(); $('resultat').hidden = true; montrerLecture(false);
  };
  $('histoire').oninput = () => { sensTexte(); dire(''); compterVoix(); garderTexte(); };
  function garderTexte() {
    if (mode === 'video') return garder('texte-video', $('histoire').value);
    ouverte.texte = $('histoire').value;
    garderMiennes();
  }
  $('vitesse').oninput = () => { afficherVitesse(); garder('vitesse', $('vitesse').value); };
})();
