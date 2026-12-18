import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { App } from './app';
import { AuthService } from './core/auth/auth.service';

function fakeAuth(roles: string[]) {
  return {
    username: signal('client1'),
    fullName: signal('Ghizlane Client'),
    roles: signal(roles),
    hasRole: (r: string) => roles.includes(r),
    logout: () => Promise.resolve()
  };
}

describe('App', () => {
  async function render(roles: string[]) {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), { provide: AuthService, useValue: fakeAuth(roles) }]
    }).compileComponents();
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('affiche uniquement le menu client pour un CLIENT', async () => {
    const el = await render(['CLIENT']);
    expect(el.textContent).toContain('ESPACE CLIENT');
    expect(el.textContent).not.toContain('ESPACE CONSEILLER');
  });

  it('affiche uniquement le menu conseiller pour un ADVISOR', async () => {
    const el = await render(['ADVISOR']);
    expect(el.textContent).toContain('ESPACE CONSEILLER');
    expect(el.textContent).not.toContain('ESPACE CLIENT');
  });
});
