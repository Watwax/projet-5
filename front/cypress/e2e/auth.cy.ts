/**
 * Registration and login through the real stack (dev server → API → MySQL).
 * Needs the API (./mvnw spring-boot:run) and the dev server (npm run start).
 */
describe('Authentication', () => {
  const suffix = Date.now();
  const user = {
    username: `cy${suffix}`,
    email: `cy${suffix}@mdd.test`,
    password: 'Secr3t!pass',
  };

  const logout = () => {
    cy.contains('button', 'Se déconnecter').click();
    cy.location('pathname').should('eq', '/');
    cy.window().its('localStorage').invoke('getItem', 'mdd_token').should('be.null');
  };

  const login = (identifier: string, password: string) => {
    cy.visit('/login');
    cy.get('#identifier').type(identifier);
    cy.get('#password').type(password, { log: false });
    cy.contains('button', 'Se connecter').click();
  };

  it('registers, logs out, then logs in by email and by username', () => {
    cy.visit('/');
    cy.contains('a', "S'inscrire").click();
    cy.location('pathname').should('eq', '/register');

    cy.get('#username').type(user.username);
    cy.get('#email').type(user.email);
    cy.get('#password').type(user.password, { log: false });
    cy.contains('button', "S'inscrire").click();

    cy.location('pathname').should('eq', '/topics');
    cy.window().its('localStorage').invoke('getItem', 'mdd_token').should('be.a', 'string');
    logout();

    login(user.email, user.password);
    cy.location('pathname').should('eq', '/topics');
    logout();

    login(user.username, user.password);
    cy.location('pathname').should('eq', '/topics');

    // The session survives a reload (token read back from localStorage).
    cy.reload();
    cy.location('pathname').should('eq', '/topics');
    logout();
  });

  it('refuses an already used email', () => {
    cy.visit('/register');
    cy.get('#username').type(`${user.username}b`);
    cy.get('#email').type(user.email);
    cy.get('#password').type(user.password, { log: false });
    cy.contains('button', "S'inscrire").click();

    cy.get('.form-error').should('contain.text', 'Cet e-mail est déjà utilisé');
    cy.location('pathname').should('eq', '/register');
  });

  it('shows the same error for a wrong password', () => {
    login(user.username, 'Wr0ng!pass');
    cy.get('.form-error').should('contain.text', 'Identifiant ou mot de passe incorrect');
    cy.location('pathname').should('eq', '/login');
  });
});
