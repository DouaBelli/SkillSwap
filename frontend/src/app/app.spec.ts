import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { Session } from './core/session';

/** The menu shows each role only the pages it may use. */
describe('App', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  afterEach(() => localStorage.clear());

  function menuLinks(): string[] {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const nav = (fixture.nativeElement as HTMLElement).querySelectorAll('.topbar-links a');
    return Array.from(nav).map((a) => a.textContent?.trim() ?? '');
  }

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('shows My credits to a student, but not Admin', () => {
    TestBed.inject(Session).setSession('token', 'Demo Student 1', 'STUDENT');
    const links = menuLinks();
    expect(links).toContain('My credits');
    expect(links).not.toContain('Admin');
  });

  it('shows Admin to the administrator, but not My credits', () => {
    TestBed.inject(Session).setSession('token', 'Demo Admin', 'ADMIN');
    const links = menuLinks();
    expect(links).toContain('Admin');
    expect(links).not.toContain('My credits');
  });
});
