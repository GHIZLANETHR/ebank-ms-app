import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreditRequests } from './credit-requests';

describe('CreditRequests', () => {
  let component: CreditRequests;
  let fixture: ComponentFixture<CreditRequests>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreditRequests],
    }).compileComponents();

    fixture = TestBed.createComponent(CreditRequests);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
