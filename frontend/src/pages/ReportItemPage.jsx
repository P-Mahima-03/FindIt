import React from 'react';
import { useNavigate } from 'react-router-dom';
import ReportForm from '../components/ReportForm';

export default function ReportItemPage() {
  const navigate = useNavigate();

  return (
    <div className="single-panel-page">
      <div className="panel panel-padded">
        <div className="panel-head">
          <div>
            <h3>Report Details</h3>
            <p className="muted-xs">
              Provide accurate details so the rightful owner or finder can easily verify the match.
            </p>
          </div>
        </div>
        <ReportForm
          onSaved={() => navigate('/my-reports')}
          onCancel={() => navigate(-1)}
        />
      </div>
    </div>
  );
}
