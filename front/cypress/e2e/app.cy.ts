describe('MDD application', () => {
  it('shows the public home page with login and register links', () => {
    cy.visit('/');
    cy.title().should('eq', 'MDD');
    cy.contains('a', 'Se connecter').should('have.attr', 'href', '/login');
    cy.contains('a', "S'inscrire").should('have.attr', 'href', '/register');
  });
});
