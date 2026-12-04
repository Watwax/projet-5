/**
 * Responsive navigation: inline header links on desktop, burger menu and drawer on mobile,
 * usable with the keyboard. Needs the API (./mvnw spring-boot:run) and the dev server (npm run start).
 */
describe('Navigation on desktop and mobile', () => {
  const suffix = Date.now();
  const user = {
    username: `nav${suffix}`,
    email: `nav${suffix}@mdd.test`,
    password: 'Secr3t!pass',
  };
  let token = '';

  before(() => {
    cy.request('POST', '/api/auth/register', user).then((response) => (token = response.body.token));
  });

  const visitLoggedIn = (url: string) =>
    cy.visit(url, { onBeforeLoad: (win) => win.localStorage.setItem('mdd_token', token) });

  it('shows the links in the header on desktop', () => {
    cy.viewport(1280, 800);
    visitLoggedIn('/feed');

    cy.get('button.menu-toggle').should('not.be.visible');
    cy.contains('nav a', 'Articles').should('be.visible').and('have.attr', 'aria-current', 'page');
    cy.contains('nav a', 'Thèmes').click();
    cy.location('pathname').should('eq', '/topics');
    cy.title().should('eq', 'Thèmes – MDD');
    cy.contains('nav a', 'Thèmes').should('have.attr', 'aria-current', 'page');
  });

  it('opens the drawer from the burger menu on mobile', () => {
    cy.viewport('iphone-x');
    visitLoggedIn('/feed');

    cy.contains('nav a', 'Thèmes').should('not.be.visible');
    cy.get('button.menu-toggle').should('have.attr', 'aria-expanded', 'false').click();
    cy.get('button.menu-toggle').should('have.attr', 'aria-expanded', 'true');
    cy.focused().should('contain.text', 'Se déconnecter');

    // Escape closes the drawer and gives the focus back to the burger button.
    cy.get('body').type('{esc}');
    cy.contains('nav a', 'Thèmes').should('not.be.visible');
    cy.focused().should('have.class', 'menu-toggle');

    // A link closes the drawer once the page has changed.
    cy.get('button.menu-toggle').click();
    cy.contains('nav a', 'Thèmes').click();
    cy.location('pathname').should('eq', '/topics');
    cy.get('nav').should('not.be.visible');

    // The profile link (avatar) sits in the drawer too.
    cy.get('button.menu-toggle').click();
    cy.contains('nav a', 'Profil').click();
    cy.location('pathname').should('eq', '/me');
    cy.get('#username').should('have.value', user.username);
  });

  it('logs out from the mobile drawer', () => {
    cy.viewport('iphone-x');
    visitLoggedIn('/feed');

    cy.get('button.menu-toggle').click();
    cy.contains('button', 'Se déconnecter').click();
    cy.location('pathname').should('eq', '/');
    cy.contains('a', 'Se connecter');
  });
});
