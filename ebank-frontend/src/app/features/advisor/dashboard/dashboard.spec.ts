import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  it('affiche les indicateurs du serveur et filtre par période', () => {
    const fixture = TestBed.createComponent(Dashboard);
    fixture.detectChanges();
    http.expectOne('http://localhost:9999/credit-requests/dashboard').flush({
      pendingCount: 2, acceptedCount: 1, rejectedCount: 1, totalCount: 4,
      averageDecisionDelayHours: 0.5, averageDecisionDelayMinutes: 30, averageDecisionDelay: 0.02
    });
    expect(fixture.componentInstance.delayLabel()).toBe('30 min');

    fixture.componentInstance.startDate = '2026-12-01';
    fixture.componentInstance.endDate = '2026-12-31';
    fixture.componentInstance.load();
    const req = http.expectOne(r => r.url === 'http://localhost:9999/credit-requests/dashboard');
    expect(req.request.params.get('startDate')).toBe('2026-12-01T00:00:00');
    expect(req.request.params.get('endDate')).toBe('2026-12-31T23:59:59');
  });
});
