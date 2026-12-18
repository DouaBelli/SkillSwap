import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { MyActivity, ratingError, reasonError } from './my-activity';
import { RequestService } from '../../core/services/request/request.service';

describe('MyActivity', () => {
  let component: MyActivity;
  let fixture: ComponentFixture<MyActivity>;
  let service: RequestService;

  const request = {
    requestId: 7, offerTitle: 'Excel basics', otherId: 1, otherName: 'Demo Volunteer 1',
    message: '', status: 'PERFORMED', performedAt: null, role: 'REQUESTER' as const,
    actions: ['CONFIRM', 'CANCEL'], rejectReason: null, cancelReason: null, rating: null,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MyActivity],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    service = TestBed.inject(RequestService);
    vi.spyOn(service, 'getSentRequests').mockReturnValue(of([]));
    vi.spyOn(service, 'getReceivedRequests').mockReturnValue(of([]));

    fixture = TestBed.createComponent(MyActivity);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('accepts a reject reason of 500 characters but not 501', () => {
    expect(reasonError('x'.repeat(500), false)).toBe('');
    expect(reasonError('x'.repeat(501), false)).toBe('The reason can be at most 500 characters.');
    expect(reasonError('', false)).toBe('');   // the reject reason is optional

    const reject = vi.spyOn(service, 'rejectRequest');
    component.handleAction({ ...request, role: 'VOLUNTEER', status: 'PENDING' }, 'REJECT');
    component.rejectReason.set('x'.repeat(501));
    component.submitReject();
    expect(reject).not.toHaveBeenCalled();
    expect(component.dialogError()).toBe('The reason can be at most 500 characters.');
  });

  it('needs a reason to cancel', () => {
    expect(reasonError('   ', true)).toBe('Please give a reason for cancelling.');
    expect(reasonError('Found help elsewhere', true)).toBe('');

    const cancel = vi.spyOn(service, 'cancelRequest');
    component.handleAction(request, 'CANCEL');
    component.cancelReason.set('   ');
    component.confirmCancel();
    expect(cancel).not.toHaveBeenCalled();
    expect(component.dialogError()).toBe('Please give a reason for cancelling.');
  });

  it('allows a rating from 1 to 5 stars or none', () => {
    expect(ratingError(0)).toBe('');
    for (const n of [1, 2, 3, 4, 5]) expect(ratingError(n)).toBe('');
    expect(ratingError(6)).toBe('The rating must be from 1 to 5 stars.');
    expect(ratingError(2.5)).toBe('The rating must be from 1 to 5 stars.');

    component.setRating(4);
    expect(component.rating()).toBe(4);
    component.setRating(4);   // a second click on the same star removes the rating
    expect(component.rating()).toBe(0);
  });
});
