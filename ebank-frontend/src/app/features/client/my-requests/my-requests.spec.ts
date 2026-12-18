import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MyRequests } from './my-requests';

describe('MyRequests', () => {
  let fixture: ComponentFixture<MyRequests>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MyRequests],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(MyRequests);
    fixture.detectChanges();
  });

  it('charge ses données depuis la Gateway', () => {
    const req = http.expectOne(r => r.url.startsWith('http://localhost:9999/'));
    expect(req.request.method).toBe('GET');
    expect(fixture.componentInstance).toBeTruthy();
  });
});
