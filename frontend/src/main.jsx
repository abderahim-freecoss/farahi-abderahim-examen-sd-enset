import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const etats = { PENDING: 'En attente', EXECUTED: 'Exécuté', REJECTED: 'Rejeté', CANCELED: 'Annulé' };
const montant = new Intl.NumberFormat('fr-MA', { style: 'currency', currency: 'MAD' });
const date = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' });

async function api(path, method = 'GET', data) {
  const response = await fetch('/api/' + path, {
    method,
    ...(data && { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  });
  const payload = await response.json().catch(() => null);
  if (!response.ok) throw Object.assign(new Error(payload?.message || 'Le service est indisponible.'), { status: response.status });
  return payload;
}

async function attendreProjection(path, critere) {
  for (let i = 0; i < 16; i += 1) {
    try {
      if (critere(await api(path))) return;
    } catch (error) {
      if (error.status !== 404) throw error;
    }
    await new Promise(resolve => setTimeout(resolve, 500));
  }
  throw new Error('Commande acceptée. La liste sera mise à jour dès que la projection sera disponible.');
}

function App() {
  const [beneficiaires, setBeneficiaires] = useState([]);
  const [virements, setVirements] = useState([]);
  const [conversation, setConversation] = useState([]);
  const [operation, setOperation] = useState('');
  const [notification, setNotification] = useState(null);
  const [section, setSection] = useState('virements');

  async function actualiser() {
    const [personnes, transferts] = await Promise.all([api('beneficiaires'), api('virements')]);
    setBeneficiaires(personnes);
    setVirements(transferts);
  }
  useEffect(() => { actualiser().catch(error => setNotification({ erreur: true, texte: error.message })); }, []);

  async function agir(id, action) {
    setOperation(id);
    setNotification(null);
    try {
      await action();
    } catch (error) {
      setNotification({ erreur: true, texte: error.message });
    } finally {
      setOperation('');
    }
  }

  function soumettre(event, id, action) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form));
    agir(id, async () => {
      await action(values);
      form.reset();
    });
  }

  async function creer(resource, values) {
    const record = await api(resource, 'POST', values);
    await attendreProjection(resource + '/' + record.id, Boolean);
    await actualiser();
    setNotification({ texte: 'Enregistrement confirmé.' });
  }

  const labels = { virements: 'Virements', beneficiaires: 'Bénéficiaires', assistant: 'Assistant' };
  return <>
    <a className="skip" href="#contenu">Aller au contenu</a>
    <header><div className="shell top">
      <div className="brand">Banque <span>ENSET</span></div>
      <nav aria-label="Rubriques">
        {Object.entries(labels).map(([key, label]) => <button key={key} type="button"
          aria-current={section === key ? 'page' : undefined}
          onClick={() => { setSection(key); setNotification(null); }}>{label}</button>)}
      </nav>
    </div></header>
    <main id="contenu" className="shell">
      <div className="heading">
        <div><p className="context">Espace de démonstration</p><h1>{labels[section]}</h1></div>
        {section !== 'assistant' && <button type="button" className="secondary" disabled={Boolean(operation)}
          onClick={() => agir('refresh', actualiser)}>Actualiser</button>}
      </div>
      {notification && <p className={notification.erreur ? 'notification error' : 'notification'}
        role={notification.erreur ? 'alert' : 'status'}>{notification.texte}</p>}

      {section === 'beneficiaires' && <div className="layout">
        <section className="panel"><h2>Liste des bénéficiaires</h2>
          {beneficiaires.length === 0 ? <p>Aucun bénéficiaire enregistré.</p> :
            <ul className="records">{beneficiaires.map(item => <li key={item.id}>
              <strong>{item.prenom} {item.nom}</strong><span>{item.type === 'PHYSIQUE' ? 'Personne physique' : 'Personne morale'}</span>
              <samp>{item.rib}</samp>
            </li>)}</ul>}
        </section>
        <section className="panel"><h2>Nouveau bénéficiaire</h2>
          <form onSubmit={event => soumettre(event, 'creation', values => creer('beneficiaires', values))}>
            <label>Nom <input name="nom" required maxLength={100} /></label>
            <label>Prénom <input name="prenom" required maxLength={100} /></label>
            <label>RIB <input name="rib" inputMode="numeric" pattern="[0-9]{24}" aria-describedby="rib-aide" required /></label>
            <small id="rib-aide">24 chiffres, sans espaces.</small>
            <label>Type de personne <select name="type"><option value="PHYSIQUE">Physique</option><option value="MORALE">Morale</option></select></label>
            <button disabled={Boolean(operation)}>Ajouter le bénéficiaire</button>
          </form>
        </section>
      </div>}

      {section === 'virements' && <div className="layout">
        <section className="panel"><h2>Historique des virements</h2>
          {virements.length === 0 ? <p>Aucun virement enregistré.</p> :
            <ul className="records">{[...virements].sort((a, b) => b.date.localeCompare(a.date)).map(item => <li key={item.id}>
              <div className="row"><strong>{item.description}</strong><b>{montant.format(item.montant)}</b></div>
              <div className="row"><span>{date.format(new Date(item.date))} · {item.type === 'NORMAL' ? 'Normal' : 'Instantané'}</span>
              <span className={'status ' + item.etat.toLowerCase()}>{etats[item.etat]}</span></div>
              {item.etat === 'PENDING' && <div className="actions">
                {['EXECUTED', 'REJECTED', 'CANCELED'].map(etat => <button type="button" key={etat}
                  className="secondary" disabled={Boolean(operation)} onClick={() => agir(item.id, async () => {
                    await api('virements/' + item.id + '/etat', 'PATCH', { etat });
                    await attendreProjection('virements/' + item.id, value => value.etat === etat);
                    await actualiser();
                    setNotification({ texte: 'État mis à jour.' });
                  })}>{{ EXECUTED: 'Exécuter', REJECTED: 'Rejeter', CANCELED: 'Annuler' }[etat]}</button>)}
              </div>}
            </li>)}</ul>}
        </section>
        <section className="panel"><h2>Nouveau virement</h2>
          <form onSubmit={event => soumettre(event, 'creation', values => creer('virements', values))}>
            <label>Bénéficiaire <select name="beneficiaireId" defaultValue="" required>
              <option value="" disabled>Choisir un bénéficiaire</option>
              {beneficiaires.map(item => <option key={item.id} value={item.id}>{item.prenom} {item.nom}</option>)}
            </select></label>
            <label>RIB du compte débité <input name="ribCompteDebite" inputMode="numeric" pattern="[0-9]{24}" required /></label>
            <label>Montant en DH <input name="montant" type="number" min="100.01" step="0.01" required /></label>
            <label>Description <input name="description" required maxLength={255} /></label>
            <label>Type <select name="type"><option value="NORMAL">Normal</option><option value="INSTANTANE">Instantané</option></select></label>
            {beneficiaires.length === 0 && <p><button type="button" className="secondary" onClick={() => setSection('beneficiaires')}>Ajouter d’abord un bénéficiaire</button></p>}
            <button disabled={Boolean(operation) || beneficiaires.length === 0}>Créer le virement</button>
          </form>
        </section>
      </div>}

      {section === 'assistant' && <section className="panel assistant">
        <h2>Consulter vos données de test</h2>
        <div className="transcript" role="log" aria-label="Conversation">
          {conversation.length === 0 && <p>Essayez « Quels sont mes derniers virements ? »</p>}
          {conversation.map((item, i) => <article key={i}>
            <p><strong>Vous</strong> {item.question}</p>
            <p className="reply"><strong>Assistant</strong> {item.reponse}</p>
            {item.outils.length > 0 && <small>Outils utilisés · {item.outils.join(', ')}</small>}
          </article>)}
        </div>
        <form onSubmit={event => soumettre(event, 'chat', async ({ question }) => {
          const result = await api('chat', 'POST', { question });
          setConversation(items => [...items, { question, ...result }]);
        })}>
          <label>Votre question <input name="question" required maxLength={500} /></label>
          <button disabled={Boolean(operation)}>{operation === 'chat' ? 'Lecture en cours…' : 'Envoyer'}</button>
        </form>
      </section>}
    </main>
  </>;
}

createRoot(document.getElementById('root')).render(<App />);
