import { integer, point, requireThat } from './validation.js';

export const shippingFee = meters => Math.floor(meters / 2000) * 5000;

function estimate(a, b) {
  const rad = Math.PI / 180;
  const dLat = (b.latitude - a.latitude) * rad;
  const dLon = (b.longitude - a.longitude) * rad;
  const h = Math.sin(dLat/2) ** 2 + Math.cos(a.latitude*rad) * Math.cos(b.latitude*rad) * Math.sin(dLon/2) ** 2;
  return Math.round(1.3 * 12742000 * Math.asin(Math.sqrt(Math.min(h, 1))));
}

export async function route(origin, destination) {
  const a = point(origin);
  const b = point(destination);
  const demo = process.env.DEMO_ROUTE;
  const failure = 'Rute tidak ditemukan. Ganti alamat atau coba lagi.';
  if (demo && process.env.NODE_ENV !== 'production') {
    requireThat(demo !== 'fail', failure, 422);
    return { distance_meters: integer(demo, 'Jarak uji', 0), route_source: 'Simulasi' };
  }
  const base = (process.env.OSRM_URL || 'https://router.project-osrm.org').replace(/\/$/, '');
  const coordinates = [a,b].map(p => p.longitude + ',' + p.latitude).join(';');
  let result;
  try {
    const response = await fetch(base + '/route/v1/driving/' + coordinates + '?overview=false', {
      signal: AbortSignal.timeout(Number(process.env.ROUTE_TIMEOUT_MS || 6500))
    });
    result = await response.json();
  } catch (error) {
    if (error.name === 'TimeoutError' && process.env.ROUTE_FALLBACK === 'true') {
      return { distance_meters: estimate(a,b), route_source: 'Estimasi jarak × 1,3' };
    }
    requireThat(false, failure, 503);
  }
  const meters = result.routes?.[0]?.distance;
  requireThat(result.code === 'Ok' && Number.isFinite(meters) && meters >= 0, failure);
  return { distance_meters: Math.floor(meters), route_source: 'Rute jalan' };
}
