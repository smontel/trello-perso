import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideState, provideStore, Store } from '@ngrx/store';

import { AuthActions } from './auth.actions';
import { authInterceptor } from './auth.interceptor';
import { authFeature } from './auth.reducer';
import { selectAccessToken } from './auth.selectors';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let store: Store;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideStore(),
        provideState(authFeature)
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    store = TestBed.inject(Store);
  });

  afterEach(() => {
    httpMock.verify();
  });

  function login(accessToken: string): void {
    store.dispatch(AuthActions.loginSuccess({ tokens: { accessToken, tokenType: 'Bearer', expiresIn: 900 } }));
  }

  it('on a 401, refreshes once and replays the original request with the new token', () => {
    login('stale');

    let result: unknown;
    http.get('/api/boards/1').subscribe((res) => (result = res));

    const first = httpMock.expectOne('/api/boards/1');
    expect(first.request.headers.get('Authorization')).toBe('Bearer stale');
    first.flush(null, { status: 401, statusText: 'Unauthorized' });

    const refresh = httpMock.expectOne('http://localhost:8080/api/auth/refresh');
    expect(refresh.request.headers.has('Authorization')).toBe(false);
    refresh.flush({ accessToken: 'fresh', tokenType: 'Bearer', expiresIn: 900 });

    const replay = httpMock.expectOne('/api/boards/1');
    expect(replay.request.headers.get('Authorization')).toBe('Bearer fresh');
    replay.flush({ ok: true });

    expect(result).toEqual({ ok: true });
    expect(store.selectSignal(selectAccessToken)()).toBe('fresh');
  });

  it('issues a single refresh for several concurrent 401s, and replays both requests', () => {
    login('stale');

    let resultA: unknown;
    let resultB: unknown;
    http.get('/api/a').subscribe((res) => (resultA = res));
    http.get('/api/b').subscribe((res) => (resultB = res));

    httpMock.expectOne('/api/a').flush(null, { status: 401, statusText: 'Unauthorized' });
    httpMock.expectOne('/api/b').flush(null, { status: 401, statusText: 'Unauthorized' });

    // expectOne enforces that exactly one refresh request was made for both 401s combined.
    httpMock.expectOne('http://localhost:8080/api/auth/refresh').flush({
      accessToken: 'fresh',
      tokenType: 'Bearer',
      expiresIn: 900
    });

    httpMock.expectOne('/api/a').flush('A');
    httpMock.expectOne('/api/b').flush('B');

    expect(resultA).toBe('A');
    expect(resultB).toBe('B');
  });

  it('on a failed refresh, propagates the original error without retrying, and clears the session', () => {
    login('stale');

    let error: unknown;
    http.get('/api/a').subscribe({ error: (e: unknown) => (error = e) });

    httpMock.expectOne('/api/a').flush(null, { status: 401, statusText: 'Unauthorized' });
    httpMock
      .expectOne('http://localhost:8080/api/auth/refresh')
      .flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(error).toBeInstanceOf(HttpErrorResponse);
    expect((error as HttpErrorResponse).status).toBe(401);
    expect(store.selectSignal(selectAccessToken)()).toBeNull();
    // httpMock.verify() in afterEach confirms no further refresh/replay was attempted.
  });
});
