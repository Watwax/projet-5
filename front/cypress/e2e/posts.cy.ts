/**
 * Subscriptions, posts, comments, feed and profile through the real stack
 * (dev server → API → MySQL). Needs the API (./mvnw spring-boot:run) and the dev server (npm run start).
 */
describe('Topics, posts and profile', () => {
  const suffix = Date.now();
  const user = {
    username: `cyp${suffix}`,
    email: `cyp${suffix}@mdd.test`,
    password: 'Secr3t!pass',
  };
  const title = `Article Cypress ${suffix}`;

  before(() => {
    cy.request('POST', '/api/auth/register', user);
  });

  beforeEach(() => {
    cy.visit('/login');
    cy.get('#identifier').type(user.username);
    cy.get('#password').type(user.password, { log: false });
    cy.contains('button', 'Se connecter').click();
    cy.location('pathname').should('eq', '/feed');
  });

  it('subscribes to a topic, writes a post, comments it and finds it in the feed', () => {
    cy.contains('.empty', 'Aucun article');

    // Subscribe: the button becomes disabled and reads "Déjà abonné".
    cy.contains('nav a', 'Thèmes').click();
    cy.contains('.topic', 'Java').within(() => {
      cy.contains('button', 'S’abonner').click();
      cy.contains('button', 'Déjà abonné').should('be.disabled');
    });
    cy.reload();
    cy.contains('.topic', 'Java').contains('button', 'Déjà abonné').should('be.disabled');

    // Create a post: only topic, title and content are asked.
    cy.contains('nav a', 'Articles').click();
    cy.contains('a', 'Créer un article').click();
    cy.location('pathname').should('eq', '/posts/new');
    cy.get('#topic').select('Java');
    cy.get('#title').type(title);
    cy.get('#content').type('Premier paragraphe.\nSecond paragraphe.');
    cy.contains('button', 'Créer').click();

    // Post page: author and date set by the server.
    cy.location('pathname').should('match', /^\/posts\/\d+$/);
    cy.get('h1').should('have.text', title);
    cy.get('article .meta').should('contain.text', user.username).and('contain.text', 'Java');
    cy.contains('.empty', 'Aucun commentaire');

    cy.get('#comment').type('Un commentaire Cypress');
    cy.contains('button', 'Envoyer').click();
    cy.get('.comment').should('have.length', 1).and('contain.text', user.username).and('contain.text', 'Un commentaire Cypress');
    cy.get('#comment').should('have.value', '');

    // Comment persisted.
    cy.reload();
    cy.get('.comment').should('have.length', 1);

    // Feed: the post is there, and the sort toggles.
    cy.contains('nav a', 'Articles').click();
    cy.contains('a.post-link', title).should('be.visible');
    cy.get('button.sort').should('have.attr', 'aria-label').and('contain', 'plus récents');
    cy.get('button.sort').click();
    cy.get('button.sort').should('have.attr', 'aria-label').and('contain', 'plus anciens');
    cy.contains('a.post-link', title).click();
    cy.get('h1').should('have.text', title);
  });

  it('unsubscribes from the profile page, then the feed is empty again', () => {
    cy.contains('nav a', 'Profil').click();
    cy.location('pathname').should('eq', '/me');
    cy.get('#username').should('have.value', user.username);
    cy.get('#email').should('have.value', user.email);

    cy.contains('.topic', 'Java').contains('button', 'Se désabonner').click();
    cy.contains('.topic', 'Java').should('not.exist');
    cy.contains('Vous n’êtes abonné à aucun thème.');

    cy.contains('nav a', 'Articles').click();
    cy.contains('.empty', 'Aucun article');

    cy.contains('nav a', 'Thèmes').click();
    cy.contains('.topic', 'Java').contains('button', 'S’abonner').should('be.enabled');
  });

  it('updates the username and keeps the session', () => {
    const newUsername = `${user.username}x`;
    cy.contains('nav a', 'Profil').click();
    cy.get('#username').clear().type(newUsername);
    cy.contains('button', 'Sauvegarder').click();
    cy.contains('.form-success', 'Profil mis à jour');

    cy.reload();
    cy.get('#username').should('have.value', newUsername);

    // Restore the username for the other tests of a re-run.
    cy.get('#username').clear().type(user.username);
    cy.contains('button', 'Sauvegarder').click();
    cy.contains('.form-success', 'Profil mis à jour');
  });

  it('shows the API error for an unknown post', () => {
    cy.visit('/posts/999999');
    cy.get('.form-error').should('contain.text', 'Article introuvable');
  });
});
