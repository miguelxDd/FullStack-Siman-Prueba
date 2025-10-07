import React from 'react';
import { ProgressBar } from 'primereact/progressbar';

export default function Loader() {
  return <ProgressBar mode="indeterminate" style={{ height: '6px' }} />;
}
