import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { CreditRequest } from './credit-request';

describe('CreditRequest', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreditRequest],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  it("n'envoie rien tant que le formulaire est invalide", () => {
    const component = TestBed.createComponent(CreditRequest).componentInstance;
    component.creditForm.setValue({ amount: 500, duration: 24 });
    component.review();
    expect(component.step()).toBe('form');
    http.expectNone(() => true);
  });

  it('récapitule, puis dépose après confirmation et affiche la référence', () => {
    const component = TestBed.createComponent(CreditRequest).componentInstance;
    component.creditForm.setValue({ amount: 50000, duration: 24 });

    component.review();
    expect(component.step()).toBe('confirm');
    http.expectNone(() => true);

    component.confirm();
    const req = http.expectOne('http://localhost:9999/credit-requests');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ amount: 50000, duration: 24 });
    req.flush({ reference: 'CR-20261218-ABC123', status: 'PENDING', amount: 50000, duration: 24 });

    expect(component.step()).toBe('done');
    expect(component.created()?.reference).toBe('CR-20261218-ABC123');
  });
});
