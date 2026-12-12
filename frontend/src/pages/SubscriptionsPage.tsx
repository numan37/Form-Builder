import { useState } from 'react';
import { useCreateSubscription, useSubscriptions, useTestSubscription } from '../hooks/useSubscriptions';

export default function SubscriptionsPage() {
  const subscriptions = useSubscriptions();
  const createSubscription = useCreateSubscription();
  const testSubscription = useTestSubscription();
  const [targetUrl, setTargetUrl] = useState('');
  const [secret, setSecret] = useState('');

  const create = async (event: React.FormEvent) => {
    event.preventDefault();
    await createSubscription.mutateAsync({ targetUrl, secret, eventTypes: ['record.created'], fieldAllowlist: [] });
    setTargetUrl('');
    setSecret('');
  };

  return (
    <section className="welcome compact">
      <h1>Subscriptions</h1>
      <form className="form-stack" onSubmit={create}>
        <input value={targetUrl} onChange={event => setTargetUrl(event.target.value)} placeholder="Webhook URL" type="url" required />
        <input value={secret} onChange={event => setSecret(event.target.value)} placeholder="HMAC secret" type="password" required />
        <button type="submit" disabled={createSubscription.isPending}>Add subscription</button>
      </form>
      {createSubscription.isError && <p role="alert">{createSubscription.error.message}</p>}
      {subscriptions.isLoading && <p>Loading subscriptions...</p>}
      {subscriptions.isError && <p role="alert">{subscriptions.error.message}</p>}
      <div className="cards">{(subscriptions.data || []).map(subscription => <article key={subscription.id}><h2>{subscription.targetUrl}</h2><button type="button" disabled={testSubscription.isPending} onClick={() => testSubscription.mutate(subscription.id)}>Test</button></article>)}</div>
      {testSubscription.isError && <p role="alert">{testSubscription.error.message}</p>}
      {testSubscription.isSuccess && <p>{testSubscription.data}</p>}
    </section>
  );
}
