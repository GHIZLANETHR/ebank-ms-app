import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CreditRequests } from './credit-requests';

describe('CreditRequests', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreditRequests],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  it('exige un motif puis envoie la décision', () => {
    const fixture = TestBed.createComponent(CreditRequests);
    fixture.detectChanges();
    const pending = {
      id: 1, reference: 'CR-1', amount: 1000, duration: 12, status: 'PENDING' as const,
      source: 'TELEGRAM' as const, submissionDate: '2026-12-18T10:00:00', customerUsername: 'client1'
    };
    http.expectOne(r => r.url === 'http://localhost:9999/credit-requests/period').flush([pending]);

    const c = fixture.componentInstance;
    c.selectRequest(pending);
    c.makeDecision('ACCEPTED');
    expect(c.error()).toContain('motif');
    http.expectNone('http://localhost:9999/credit-requests/CR-1/decision');

    c.decisionReason = 'Dossier complet';
    c.makeDecision('ACCEPTED');
    const req = http.expectOne('http://localhost:9999/credit-requests/CR-1/decision');
    expect(req.request.body).toEqual({ status: 'ACCEPTED', reason: 'Dossier complet' });
    req.flush({ ...pending, status: 'ACCEPTED', reason: 'Dossier complet' });
    expect(c.requests()[0].status).toBe('ACCEPTED');
  });
});
