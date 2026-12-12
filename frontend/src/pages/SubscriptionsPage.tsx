import { useEffect, useState } from 'react';
import { subscriptionsApi, type Subscription } from '../api/subscriptions';

export default function SubscriptionsPage() {
  const [subscriptions, setSubscriptions] = useState<Subscription[]>([]);
  const [targetUrl, setTargetUrl] = useState('');
  const [secret, setSecret] = useState('');

  const refresh = () => subscriptionsApi.list().then(setSubscriptions).catch(() => setSubscriptions([]));
  useEffect(() => { refresh(); }, []);

  const create = async () => {
    await subscriptionsApi.create({ targetUrl, secret, eventTypes: ['record.created'], fieldAllowlist: [] });
    setTargetUrl('');
    setSecret('');
    refresh();
  };

  return (
    <section className="welcome compact">
      <h1>Subscriptions</h1>
      <div className="form-stack">
        <input value={targetUrl} onChange={event => setTargetUrl(event.target.value)} placeholder="Webhook URL" />
        <input value={secret} onChange={event => setSecret(event.target.value)} placeholder="HMAC secret" type="password" />
        <button type="button" onClick={create}>Add subscription</button>
      </div>
      <div className="cards">{subscriptions.map(subscription => <article key={subscription.id}><h2>{subscription.targetUrl}</h2><button type="button" onClick={() => subscriptionsApi.test(subscription.id)}>Test</button></article>)}</div>
    </section>
  );
}
